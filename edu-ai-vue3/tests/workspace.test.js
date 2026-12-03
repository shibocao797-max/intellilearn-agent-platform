import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'
import test from 'node:test'
import vm from 'node:vm'
import { t } from '../src/locales/index.js'

const require = createRequire(new URL('../package.json', import.meta.url))
const vue = require('vue')
const source = readFileSync(new URL('../src/stores/workspace.js', import.meta.url), 'utf8')
  .replace(/^import .*$/gm, '')
  .replace(/^export \{.*\}\s*$/gm, '')
const cacheKey = 'eduai-workspace-v2:12'
const metadata = name => ({
  projects: [{ id: 'project-a', name, sessionIds: ['session-a'], collapsed: false, createdAt: '2026-12-01T12:00:00Z' }],
  sessionNames: {}, coordinatorNickname: 'Study partner', activeProjectId: 'project-a', activeSessionId: 'session-a'
})
const settle = () => new Promise(resolve => setImmediate(resolve))

function fixture(options = {}) {
  const account = { id: 12, token: 'test-token' }
  const entries = new Map(Object.entries(options.cache || {}))
  const saves = []
  const api = {
    workspace: async () => ({ code: 200, data: metadata('Server project') }),
    sessions: async () => ({ code: 200, data: [{ sessionId: 'session-a', title: 'A lesson', lastActiveTime: '2026-12-01T12:00:00Z', messageCount: 2 }] }),
    newSession: async () => ({ code: 200, data: { sessionId: 'session-new' } }),
    deleteSession: async () => ({ code: 200 }),
    saveWorkspace: async payload => { saves.push(JSON.parse(JSON.stringify(payload))); return { code: 200 } },
    ...options.api
  }
  const context = vm.createContext({
    ...vue, authApi: { getInfo: async () => ({ code: 200, user: { userId: account.id, userName: 'learner' }, roles: ['student'] }) },
    eduApi: api, getAuthProfile: () => null, getToken: () => account.token, setAuthProfile: () => {},
    localStorage: { getItem: key => entries.get(key) ?? null, setItem: (key, value) => entries.set(key, String(value)), removeItem: key => entries.delete(key) },
    console, t
  })
  const store = vm.runInContext(`${source}\nuseWorkspaceStore()`, context)
  return { store, api, entries, saves, account }
}

test('failed saves remain visible and manual synchronization cannot claim success', async () => {
  const { store, api, entries } = fixture()
  await store.initialize()
  await settle()
  api.saveWorkspace = async () => { throw new Error('Network unavailable') }
  store.renameProject('project-a', 'Unsynced lesson')
  await settle()
  assert.equal(store.state.syncStatus, 'error')
  assert.equal(store.state.projects[0].name, 'Unsynced lesson')
  assert.equal(JSON.parse(entries.get(cacheKey)).pendingSync, true)
  await assert.rejects(store.refreshWorkspace(), /Network unavailable/)
  assert.equal(store.state.projects[0].name, 'Unsynced lesson')
})

test('retry uploads the latest preserved edits before reporting synchronization success', async () => {
  const { store, api, entries, saves } = fixture()
  await store.initialize()
  await settle()
  api.saveWorkspace = async () => { throw new Error('Temporarily offline') }
  store.renameProject('project-a', 'Latest lesson')
  await settle()
  api.saveWorkspace = async payload => { saves.push(JSON.parse(JSON.stringify(payload))); return { code: 200 } }
  assert.equal(await store.refreshWorkspace(), true)
  assert.equal(store.state.syncStatus, 'synced')
  assert.equal(saves.at(-1).projects[0].name, 'Latest lesson')
  assert.equal(JSON.parse(entries.get(cacheKey)).pendingSync, false)
})

test('a failed initial read never replaces an unknown remote workspace', async () => {
  const { store, saves } = fixture({ api: { workspace: async () => { throw new Error('Cannot load workspace') } } })
  await store.initialize()
  store.createProject('Local draft')
  await settle()
  assert.equal(saves.length, 0)
  assert.equal(store.state.syncStatus, 'error')
  assert.equal(store.state.projects[0].name, 'Local draft')
})

test('unsynced cached names survive reload instead of being replaced by the older server snapshot', async () => {
  const { store, saves } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Local lesson'), pendingSync: true }) } })
  await store.initialize()
  await settle()
  assert.equal(store.state.projects[0].name, 'Local lesson')
  assert.equal(saves.at(-1).projects[0].name, 'Local lesson')
})

test('pending cached edits survive an initial workspace read failure and a later manual retry', async () => {
  const { store, api, saves } = fixture({
    cache: { [cacheKey]: JSON.stringify({ ...metadata('Pending lesson'), pendingSync: true }) },
    api: { workspace: async () => { throw new Error('Initial read failed') } }
  })
  await store.initialize()
  api.workspace = async () => ({ code: 200, data: metadata('Older server lesson') })
  assert.equal(await store.refreshWorkspace(), true)
  assert.equal(store.state.projects[0].name, 'Pending lesson')
  assert.equal(saves.at(-1).projects[0].name, 'Pending lesson')
})

test('pending cached edits survive an initial session read failure and a later manual retry', async () => {
  const { store, api, saves } = fixture({
    cache: { [cacheKey]: JSON.stringify({ ...metadata('Pending lesson'), pendingSync: true }) },
    api: { sessions: async () => { throw new Error('Initial sessions failed') } }
  })
  await store.initialize()
  api.sessions = async () => ({ code: 200, data: [{ sessionId: 'session-a', title: 'A lesson', lastActiveTime: '2026-12-01T12:00:00Z', messageCount: 2 }] })
  assert.equal(await store.refreshWorkspace(), true)
  assert.equal(store.state.projects[0].name, 'Pending lesson')
  assert.equal(saves.at(-1).projects[0].name, 'Pending lesson')
})

test('edits made while the initial workspace read is pending survive the remote response', async () => {
  let release
  const { store, saves } = fixture({
    cache: { [cacheKey]: JSON.stringify({ ...metadata('Cached lesson'), pendingSync: false }) },
    api: { workspace: () => new Promise(resolve => { release = resolve }) }
  })
  const initializing = store.initialize()
  await settle()
  store.renameProject('project-a', 'Edit during load')
  release({ code: 200, data: metadata('Older server lesson') })
  await initializing
  await settle()
  assert.equal(store.state.projects[0].name, 'Edit during load')
  assert.equal(saves.at(-1).projects[0].name, 'Edit during load')
})

test('concurrent edits during initial session loading stay pending until a complete retry', async () => {
  let release
  const { store, api, saves } = fixture({
    api: { sessions: () => new Promise(resolve => { release = resolve }) }
  })
  const initializing = store.initialize()
  await settle()
  store.renameProject('project-a', 'Edit during sessions')
  release({ code: 200, data: [{ sessionId: 'session-a', title: 'A lesson' }] })
  await initializing
  await settle()
  assert.equal(saves.length, 0)
  assert.equal(store.state.syncStatus, 'error')
  assert.equal(store.state.projects[0].name, 'Edit during sessions')
  api.sessions = async () => ({ code: 200, data: [{ sessionId: 'session-a', title: 'A lesson' }] })
  assert.equal(await store.refreshWorkspace(), true)
  assert.equal(saves.at(-1).projects[0].name, 'Edit during sessions')
})

test('a late session creation cannot repopulate the workspace after logout', async () => {
  const { store, api, entries } = fixture()
  await store.initialize()
  await settle()
  let release
  api.newSession = () => new Promise(resolve => { release = resolve })
  const creating = store.createSessionInActiveProject()
  await settle()
  store.clear()
  release({ code: 200, data: { sessionId: 'old-account-session' } })
  await assert.rejects(creating, { message: t('Your account or workspace changed. Refresh before trying again.') })
  await settle()
  assert.equal(store.state.sessions.length, 0)
  assert.equal(store.state.projects.length, 0)
  assert.equal(entries.has(cacheKey), false)
})

test('a late session deletion cannot alter the next account workspace', async () => {
  const { store, api, account } = fixture()
  await store.initialize()
  await settle()
  let release
  api.deleteSession = () => new Promise(resolve => { release = resolve })
  const deleting = store.deleteSession('session-a')
  await settle()
  account.id = 34
  account.token = 'next-account-token'
  await store.initialize()
  release({ code: 200 })
  await assert.rejects(deleting, { message: t('Your account or workspace changed. Refresh before trying again.') })
  await settle()
  assert.equal(store.state.currentUserId, '34')
  assert.equal(store.state.sessions.length, 1)
  assert.equal(store.state.sessions[0].sessionId, 'session-a')
})

test('project deletion stops issuing requests after an account switch', async () => {
  const serverMetadata = metadata('Two sessions')
  serverMetadata.projects[0].sessionIds.push('session-b')
  const requests = []
  let release
  const { store, account } = fixture({
    api: {
      workspace: async () => ({ code: 200, data: serverMetadata }),
      sessions: async () => ({ code: 200, data: [{ sessionId: 'session-a' }, { sessionId: 'session-b' }] }),
      deleteSession: sessionId => {
        requests.push(sessionId)
        return requests.length === 1 ? new Promise(resolve => { release = resolve }) : Promise.resolve({ code: 200 })
      }
    }
  })
  await store.initialize()
  await settle()
  const deleting = store.deleteProject('project-a')
  await settle()
  account.id = 34
  account.token = 'next-account-token'
  await store.initialize()
  release({ code: 200 })
  await assert.rejects(deleting, { message: t('Your account or workspace changed. Refresh before trying again.') })
  assert.deepEqual(requests, ['session-a'])
  assert.equal(store.state.sessions.length, 2)
})

test('logout clears only the current account cache and late saves cannot recreate it', async () => {
  const otherCache = 'eduai-workspace-v2:34'
  const otherSidebar = 'eduai-sidebar-layout-v1:34'
  const { store, api, entries } = fixture({ cache: { [otherCache]: 'other account', [otherSidebar]: 'other layout' } })
  await store.initialize()
  await settle()
  entries.set('eduai-sidebar-layout-v1:12', 'current layout')
  let release
  api.saveWorkspace = () => new Promise(resolve => { release = resolve })
  store.renameProject('project-a', 'Pending lesson')
  await settle()
  store.clear()
  release({ code: 200 })
  await settle()
  assert.equal(entries.has(cacheKey), false)
  assert.equal(entries.has('eduai-sidebar-layout-v1:12'), false)
  assert.equal(entries.get(otherCache), 'other account')
  assert.equal(entries.get(otherSidebar), 'other layout')
  assert.equal(store.state.currentUserId, '')
})

test('a successful older save cannot mark newer failed edits as synchronized', async () => {
  const { store, api, entries } = fixture()
  await store.initialize()
  await settle()
  let release
  let calls = 0
  api.saveWorkspace = () => {
    calls += 1
    if (calls === 1) return new Promise(resolve => { release = resolve })
    return Promise.reject(new Error('Newer save failed'))
  }
  store.renameProject('project-a', 'First edit')
  await settle()
  store.renameProject('project-a', 'Second edit')
  release({ code: 200 })
  await settle()
  assert.equal(store.state.syncStatus, 'error')
  assert.equal(store.state.projects[0].name, 'Second edit')
  assert.equal(JSON.parse(entries.get(cacheKey)).pendingSync, true)
})

test('only historical English defaults reconcile and localized custom projects retain identity', async () => {
  const serverMetadata = metadata('Default project')
  serverMetadata.projects.push(
    { id: 'project-b', name: 'Default project', sessionIds: ['session-b'] },
    { id: 'project-c', name: t('Default project'), sessionIds: ['session-c'] },
    { id: 'project-d', name: t('Default project'), sessionIds: [] }
  )
  const { store } = fixture({ api: {
    workspace: async () => ({ code: 200, data: serverMetadata }),
    sessions: async () => ({ code: 200, data: [
      { sessionId: 'session-a' }, { sessionId: 'session-b' }, { sessionId: 'session-c' }
    ] })
  } })
  await store.initialize()
  await settle()
  assert.equal(store.state.projects.length, 3)
  assert.equal(store.state.projects[0].name, 'Default project')
  assert.equal(store.projectTree.value[0].name, t('Default project'))
  assert.deepEqual([...store.state.projects[0].sessionIds], ['session-a', 'session-b'])
  assert.equal(store.state.projects[1].id, 'project-c')
  assert.equal(store.state.projects[1].name, t('Default project'))
  assert.deepEqual([...store.state.projects[1].sessionIds], ['session-c'])
  assert.equal(store.state.projects[2].id, 'project-d')
  assert.equal(store.state.projects[2].name, t('Default project'))
  assert.equal(store.state.projects[2].sessionIds.length, 0)
})

test('new seed projects keep the stable internal name and localize only their display', async () => {
  const { store, saves } = fixture({ api: {
    workspace: async () => ({ code: 200, data: {} }),
    sessions: async () => ({ code: 200, data: [] })
  } })
  await store.initialize()
  await settle()
  assert.equal(store.state.projects[0].name, 'Default project')
  assert.equal(saves.at(-1).projects[0].name, 'Default project')
  assert.equal(store.projectTree.value[0].name, t('Default project'))
})
