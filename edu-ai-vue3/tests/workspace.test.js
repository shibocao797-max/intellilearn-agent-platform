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
const revision0 = 'v1:' + '0'.repeat(64)
const revision1 = 'v1:' + '1'.repeat(64)
const revision2 = 'v1:' + '2'.repeat(64)
class WorkspaceApiError extends Error {}
const metadata = name => ({
  revision: revision0,
  projects: [{ id: 'project-a', name, sessionIds: ['session-a'], collapsed: false, createdAt: '2026-12-01T12:00:00Z' }],
  sessionNames: {}, coordinatorNickname: 'Study partner', activeProjectId: 'project-a', activeSessionId: 'session-a'
})
const settle = () => new Promise(resolve => setImmediate(resolve))

function fixture(options = {}) {
  const account = { id: 12, token: 'test-token' }
  const entries = new Map(Object.entries(options.cache || {}))
  const saves = []
  let serverMetadata = metadata('Server project')
  const api = {
    workspace: async () => ({ code: 200, data: JSON.parse(JSON.stringify(serverMetadata)) }),
    sessions: async () => ({ code: 200, data: [{ sessionId: 'session-a', title: 'A lesson', lastActiveTime: '2026-12-01T12:00:00Z', messageCount: 2 }] }),
    newSession: async () => ({ code: 200, data: { sessionId: 'session-new' } }),
    deleteSession: async () => ({ code: 200 }),
    saveWorkspace: async payload => {
      saves.push(JSON.parse(JSON.stringify(payload)))
      serverMetadata = { ...JSON.parse(JSON.stringify(payload)), revision: revision1 }
      return { code: 200, data: { revision: revision1 } }
    },
    ...options.api
  }
  const context = vm.createContext({
    ...vue, authApi: { getInfo: async () => ({ code: 200, user: { userId: account.id, userName: 'learner' }, roles: ['student'] }) },
    eduApi: api, getAuthProfile: () => null, getToken: () => account.token, setAuthProfile: () => {},
    localStorage: options.storage || { getItem: key => entries.get(key) ?? null, setItem: (key, value) => entries.set(key, String(value)), removeItem: key => entries.delete(key) },
    console, t, WorkspaceApiError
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
  api.saveWorkspace = async payload => { saves.push(JSON.parse(JSON.stringify(payload))); return { code: 200, data: { revision: revision1 } } }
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

test('legacy pending cached names require explicit review and are never automatically uploaded', async () => {
  const { store, saves } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Local lesson'), pendingSync: true }) } })
  await store.initialize()
  await settle()
  assert.equal(store.state.projects[0].name, 'Local lesson')
  assert.equal(saves.length, 0)
  assert.equal(store.state.syncStatus, 'conflict')
})

test('pending cached edits survive an initial workspace read failure and a later manual retry', async () => {
  const { store, api, saves } = fixture({
    cache: { [cacheKey]: JSON.stringify({ ...metadata('Pending lesson'), pendingSync: true }) },
    api: { workspace: async () => { throw new Error('Initial read failed') } }
  })
  await store.initialize()
  api.workspace = async () => ({ code: 200, data: metadata('Older server lesson') })
  assert.equal(await store.refreshWorkspace(), false)
  assert.equal(store.state.projects[0].name, 'Pending lesson')
  assert.equal(saves.length, 0)
  assert.equal(store.state.syncStatus, 'conflict')
})

test('pending cached edits survive an initial session read failure and a later manual retry', async () => {
  const { store, api, saves } = fixture({
    cache: { [cacheKey]: JSON.stringify({ ...metadata('Pending lesson'), pendingSync: true }) },
    api: { sessions: async () => { throw new Error('Initial sessions failed') } }
  })
  await store.initialize()
  api.sessions = async () => ({ code: 200, data: [{ sessionId: 'session-a', title: 'A lesson', lastActiveTime: '2026-12-01T12:00:00Z', messageCount: 2 }] })
  assert.equal(await store.refreshWorkspace(), false)
  assert.equal(store.state.projects[0].name, 'Pending lesson')
  assert.equal(saves.length, 0)
  assert.equal(store.state.syncStatus, 'conflict')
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
  assert.equal(saves.length, 0)
  assert.equal(store.state.syncStatus, 'conflict')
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
  assert.equal(await store.refreshWorkspace(), false)
  assert.equal(saves.length, 0)
  assert.equal(store.state.syncStatus, 'conflict')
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
  release({ code: 200, data: { revision: revision1 } })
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
  release({ code: 200, data: { revision: revision1 } })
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
    workspace: async () => ({ code: 200, data: { revision: 'v1:empty' } }),
    sessions: async () => ({ code: 200, data: [] })
  } })
  await store.initialize()
  await settle()
  assert.equal(store.state.projects[0].name, 'Default project')
  assert.equal(saves.at(-1).projects[0].name, 'Default project')
  assert.equal(store.projectTree.value[0].name, t('Default project'))
})

test('queued same-device writes use the latest successful revision when they execute', async () => {
  const { store, api } = fixture()
  await store.initialize()
  await settle()
  const requests = []
  let release
  api.saveWorkspace = payload => {
    requests.push(JSON.parse(JSON.stringify(payload)))
    return requests.length === 1 ? new Promise(resolve => { release = resolve }) : Promise.resolve({ code: 200, data: { revision: revision2 } })
  }
  store.renameProject('project-a', 'First edit')
  await settle()
  store.renameProject('project-a', 'Second edit')
  release({ code: 200, data: { revision: revision1 } })
  await settle()
  assert.equal(requests.length, 2)
  assert.equal(requests[1].revision, revision1)
  assert.equal(store.state.syncStatus, 'synced')
})

test('a conflict pauses queued writes and retries while preserving the newest draft', async () => {
  const { store, api, entries } = fixture()
  await store.initialize()
  await settle()
  let reject
  const requests = []
  api.saveWorkspace = payload => {
    requests.push(payload)
    return new Promise((resolve, rejectSave) => { reject = rejectSave })
  }
  store.renameProject('project-a', 'First edit')
  await settle()
  store.renameProject('project-a', 'Newest edit')
  reject(Object.assign(new Error('Conflict'), { code: 409, status: 409 }))
  await settle()
  assert.equal(requests.length, 1)
  assert.equal(store.state.syncStatus, 'conflict')
  assert.equal(JSON.parse(entries.get(cacheKey)).projects[0].name, 'Newest edit')
  assert.equal(await store.refreshWorkspace(), false)
  assert.equal(requests.length, 1)
})

test('stale or malformed-base pending drafts never acquire a fresh revision automatically', async () => {
  for (const baseRevision of [revision1, 'v2:empty', null]) {
    const { store, saves, entries } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Pending'), baseRevision, pendingSync: true }) } })
    await store.initialize()
    await settle()
    assert.equal(saves.length, 0)
    assert.equal(store.state.syncStatus, 'conflict')
    assert.equal(JSON.parse(entries.get(cacheKey)).baseRevision, baseRevision)
  }
})

test('explicit keep-local uses the reviewed revision and stays conflicted when it changes again', async () => {
  const { store, api, entries } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Local draft'), baseRevision: revision0, pendingSync: true }) }, api: {
    workspace: async () => ({ code: 200, data: { ...metadata('Remote edit'), revision: revision1 } })
  } })
  await store.initialize()
  await store.reviewWorkspaceConflict()
  store.renameProject('project-a', 'Edited after review opened')
  let sent
  api.saveWorkspace = async payload => { sent = payload; throw Object.assign(new Error('Conflict'), { code: 409, status: 409 }) }
  assert.equal(await store.keepLocalWorkspace(), false)
  assert.equal(sent.revision, revision1)
  assert.equal(sent.projects[0].name, 'Edited after review opened')
  assert.equal(store.state.syncStatus, 'conflict')
  assert.equal(JSON.parse(entries.get(cacheKey)).projects[0].name, 'Edited after review opened')
})

test('loading remote preserves a scoped recovery copy which restores into review without upload', async () => {
  const { store, saves } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Local draft'), baseRevision: revision1, pendingSync: true }) } })
  await store.initialize()
  await store.reviewWorkspaceConflict()
  assert.equal(await store.loadRemoteWorkspace(), true)
  assert.equal(store.state.projects[0].name, 'Server project')
  assert.equal(store.state.recoveryAvailable, true)
  assert.equal(await store.restoreWorkspaceRecovery(), true)
  assert.equal(store.state.projects[0].name, 'Local draft')
  assert.equal(store.state.syncStatus, 'conflict')
  assert.equal(saves.length, 0)
})

test('review-required drafts retain their original base and classification across reloads', async () => {
  let release
  const first = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Cached'), baseRevision: revision0, pendingSync: false }) }, api: {
    workspace: () => new Promise(resolve => { release = resolve })
  } })
  const initializing = first.store.initialize()
  await settle()
  first.store.renameProject('project-a', 'Edited while loading')
  release({ code: 200, data: metadata('Remote') })
  await initializing
  const cached = JSON.parse(first.entries.get(cacheKey))
  assert.equal(cached.reviewRequired, true)
  assert.equal(cached.baseRevision, revision0)
  const second = fixture({ cache: { [cacheKey]: JSON.stringify(cached) } })
  await second.store.initialize()
  assert.equal(second.store.state.syncStatus, 'conflict')
  assert.equal(second.saves.length, 0)
  assert.equal(second.store.state.sessions.length, 1)
  assert.equal(second.store.state.projects[0].name, 'Edited while loading')
})

test('workspace imports stage multilingual authored values with their original base and require review', async () => {
  const { store, saves, entries } = fixture()
  await store.initialize()
  await settle()
  const before = saves.length
  const imported = { ...metadata(t('Default project') + ' lesson'), baseRevision: revision2, origin: 'https://old.example.test', pendingSync: false }
  assert.equal(await store.importWorkspaceDraft(imported), true)
  assert.equal(saves.length, before)
  assert.equal(store.state.projects[0].name, imported.projects[0].name)
  assert.equal(store.state.syncStatus, 'conflict')
  const cached = JSON.parse(entries.get(cacheKey))
  assert.equal(cached.baseRevision, revision2)
  assert.equal(cached.origin, imported.origin)
  assert.equal(cached.reviewRequired, true)
  assert.equal(cached.pendingSync, true)
})

test('malformed imports never change the current draft or issue a workspace write', async () => {
  const { store, saves } = fixture()
  await store.initialize()
  await settle()
  const before = saves.length
  for (const bad of [
    { projects: [null] }, { ...metadata('Bad'), sessionNames: null },
    { ...metadata('Bad'), projects: [{ ...metadata('Bad').projects[0], sessionIds: [42] }] },
    { ...metadata('Bad'), userId: 34 }, { ...metadata('Bad'), coordinatorNickname: 'a'.repeat(21) }
  ]) await assert.rejects(store.importWorkspaceDraft(bad))
  assert.equal(store.state.projects[0].name, 'Server project')
  assert.equal(saves.length, before)
})

test('mismatched or string conflict codes stay ordinary errors and preserve drafts', async () => {
  for (const fields of [{ code: '409', status: 409 }, { code: 409, status: 400 }, { code: 409 }]) {
    const { store, api } = fixture()
    await store.initialize()
    await settle()
    api.saveWorkspace = async () => { throw Object.assign(new Error('Unavailable'), fields) }
    store.renameProject('project-a', 'Pending')
    await settle()
    assert.equal(store.state.syncStatus, 'error')
    assert.equal(store.state.conflict, null)
    assert.equal(store.state.projects[0].name, 'Pending')
  }
})

test('keep-local ignores duplicates and late responses after an account switch', async () => {
  const { store, api, account, entries } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Draft'), baseRevision: revision2, pendingSync: true }) } })
  await store.initialize()
  let release
  let writes = 0
  api.saveWorkspace = () => { writes += 1; return writes === 1 ? new Promise(resolve => { release = resolve }) : Promise.resolve({ code: 200, data: { revision: revision1 } }) }
  const keeping = store.keepLocalWorkspace()
  assert.equal(await store.keepLocalWorkspace(), false)
  account.id = 34
  account.token = 'account-34'
  await store.initialize()
  release({ code: 200, data: { revision: revision2 } })
  assert.equal(await keeping, false)
  assert.equal(writes, 2)
  assert.equal(store.state.currentUserId, '34')
  assert.equal(store.state.projects[0].name, 'Server project')
  assert.equal(JSON.parse(entries.get(cacheKey)).pendingSync, true)
})

test('in-memory recovery remains usable when browser storage is unavailable', async () => {
  const { store, api } = fixture({ storage: { getItem: () => null, setItem: () => { throw new Error('Disabled') }, removeItem: () => {} } })
  await store.initialize()
  await settle()
  api.saveWorkspace = async () => { throw Object.assign(new Error('Conflict'), { code: 409, status: 409 }) }
  store.renameProject('project-a', 'Private draft')
  await settle()
  await store.reviewWorkspaceConflict()
  await store.loadRemoteWorkspace()
  assert.equal(store.state.recoveryAvailable, true)
  assert.equal(store.state.localCacheAvailable, false)
  await store.restoreWorkspaceRecovery()
  assert.equal(store.state.projects[0].name, 'Private draft')
  assert.equal(store.state.syncStatus, 'conflict')
})

test('nickname conflicts never issue a rollback write and failed review keeps the draft', async () => {
  const { store, api, entries } = fixture()
  await store.initialize()
  await settle()
  let calls = 0
  api.saveWorkspace = async () => { calls += 1; throw Object.assign(new Error('Conflict'), { code: 409, status: 409 }) }
  await assert.rejects(store.setCoordinatorNickname('Pending nickname'))
  assert.equal(calls, 1)
  assert.equal(store.state.coordinatorNickname, 'Pending nickname')
  api.workspace = async () => { throw new Error('Offline') }
  assert.equal(await store.reviewWorkspaceConflict(), false)
  assert.equal(await store.keepLocalWorkspace(), false)
  assert.equal(calls, 1)
  assert.equal(JSON.parse(entries.get(cacheKey)).coordinatorNickname, 'Pending nickname')
})

test('failed conditional resolution retains the reviewed revision and original recovery provenance', async () => {
  const { store, api, entries } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Draft'), baseRevision: revision2, origin: 'old-device', pendingSync: true }) } })
  await store.initialize()
  const revisions = []
  api.saveWorkspace = async payload => { revisions.push(payload.revision); throw new Error('Offline') }
  assert.equal(await store.keepLocalWorkspace(), false)
  assert.equal(await store.keepLocalWorkspace(), false)
  assert.deepEqual(revisions, [revision0, revision0])
  assert.equal(store.state.projects[0].name, 'Draft')
  await store.loadRemoteWorkspace()
  const recovery = JSON.parse(entries.get('eduai-workspace-v2-recovery:12'))
  assert.equal(recovery.baseRevision, revision2)
  assert.equal(recovery.origin, 'old-device')
  await store.restoreWorkspaceRecovery()
  assert.equal(JSON.parse(entries.get(cacheKey)).baseRevision, revision2)
  assert.equal(JSON.parse(entries.get(cacheKey)).origin, 'old-device')
})

test('imported session aliases preserve safe object-property names as authored data', async () => {
  const { store } = fixture()
  await store.initialize()
  const imported = metadata('Imported')
  imported.sessionNames = JSON.parse('{"__proto__":"Authored alias"}')
  await store.importWorkspaceDraft(imported)
  assert.equal(Object.hasOwn(store.state.sessionNames, '__proto__'), true)
  assert.equal(store.state.sessionNames.__proto__, 'Authored alias')
})

test('failed recovery persistence stays visible after smaller active-cache writes succeed', async () => {
  const entries = new Map([[cacheKey, JSON.stringify({ ...metadata('Private draft'), baseRevision: revision2, pendingSync: true })]])
  let denyRecovery = true
  const { store } = fixture({ storage: {
    getItem: key => entries.get(key) ?? null,
    setItem: (key, value) => {
      if (denyRecovery && key === 'eduai-workspace-v2-recovery:12') throw new Error('Quota exceeded')
      entries.set(key, String(value))
    },
    removeItem: key => entries.delete(key)
  } })
  await store.initialize()
  await store.loadRemoteWorkspace()
  assert.equal(JSON.parse(entries.get(cacheKey)).pendingSync, false)
  assert.equal(store.state.recoveryAvailable, true)
  assert.equal(store.state.localCacheAvailable, false)
  assert.equal(store.state.recoveryDurable, false)
  assert.equal(entries.has('eduai-workspace-v2-recovery:12'), false)
  await store.restoreWorkspaceRecovery()
  assert.equal(store.state.projects[0].name, 'Private draft')
  assert.equal(store.state.localCacheAvailable, false)
  denyRecovery = false
  await store.loadRemoteWorkspace()
  assert.equal(store.state.recoveryDurable, true)
  assert.equal(store.state.localCacheAvailable, true)
  assert.equal(JSON.parse(entries.get('eduai-workspace-v2-recovery:12')).projects[0].name, 'Private draft')
})

test('review network failures use controlled Chinese fallback messages', async () => {
  const { store, api } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Private draft'), baseRevision: revision2, pendingSync: true }) } })
  await store.initialize()
  api.workspace = async () => { throw new TypeError('Failed to fetch') }
  assert.equal(await store.reviewWorkspaceConflict(), false)
  assert.equal(store.state.conflict.error, t('Your workspace could not be loaded. Retry synchronization.'))
  assert.equal(store.state.projects[0].name, 'Private draft')
  const safeMessage = t('A workspace revision is required. Reload before saving.')
  api.workspace = async () => { throw new WorkspaceApiError(safeMessage) }
  assert.equal(await store.reviewWorkspaceConflict(), false)
  assert.equal(store.state.conflict.error, safeMessage)
})

test('conditional-save network failures use controlled Chinese fallback messages', async () => {
  const { store, api } = fixture({ cache: { [cacheKey]: JSON.stringify({ ...metadata('Private draft'), baseRevision: revision2, pendingSync: true }) } })
  await store.initialize()
  api.saveWorkspace = async () => { throw new TypeError('Failed to fetch') }
  assert.equal(await store.keepLocalWorkspace(), false)
  assert.equal(store.state.conflict.error, t('Your latest changes have not been synced. Retry synchronization.'))
  assert.equal(store.state.projects[0].name, 'Private draft')
  const safeMessage = t('A workspace revision is required. Reload before saving.')
  api.saveWorkspace = async () => { throw new WorkspaceApiError(safeMessage) }
  assert.equal(await store.keepLocalWorkspace(), false)
  assert.equal(store.state.conflict.error, safeMessage)
})
