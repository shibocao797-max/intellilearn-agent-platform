import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'
import test from 'node:test'
import vm from 'node:vm'
import { t } from '../src/locales/index.js'

const require = createRequire(new URL('../package.json', import.meta.url))
const vue = require('vue')
const source = readFileSync(new URL('../src/views/WorkspaceTransferView.vue', import.meta.url), 'utf8')
  .match(/<script setup>([\s\S]*?)<\/script>/)[1].replace(/^import .*$/gm, '')

function fixture(options = {}) {
  const staged = []
  const navigations = []
  const account = { token: 'account-12' }
  let writes = 0
  const workspace = {
    state: { currentUserId: '12', localCacheAvailable: true },
    initialize: async () => {},
    importWorkspaceDraft: async payload => { staged.push(payload); return true },
    ...options.store
  }
  const context = vm.createContext({
    ...vue, t, useWorkspaceStore: () => workspace, useRouter: () => ({ push: path => navigations.push(path) }),
    authApi: { getInfo: async () => ({ user: { userId: 12 } }) },
    eduApi: { saveWorkspace: async () => { writes += 1 } },
    getToken: () => account.token, setAuthProfile: () => {},
    localStorage: { getItem: () => null, setItem: () => { writes += 1 } },
    window: { location: { origin: 'https://example.test' } }
  })
  const view = vm.runInContext(source + '\n({ workspacePayload, statusText, statusTone, importing, importWorkspace, openChat })', context)
  return { view, staged, navigations, account, workspace, writes: () => writes }
}

test('transfer stages authored data for review without direct PUT or cache replacement', async () => {
  const { view, staged, writes, navigations } = fixture()
  const payload = { projects: [], baseRevision: 'v1:empty', origin: 'https://old.example.test' }
  view.workspacePayload.value = JSON.stringify(payload)
  await view.importWorkspace()
  assert.equal(staged.length, 1)
  assert.equal(JSON.stringify(staged[0]), JSON.stringify(payload))
  assert.equal(writes(), 0)
  assert.equal(view.statusTone.value, 'success')
  assert.equal(view.statusText.value, t('Imported changes are saved on this device. Return to chat and review them before saving to the cloud.'))
  view.openChat()
  assert.deepEqual(navigations, ['/chat'])
})

test('transfer does not stage data if the account changes while initializing', async () => {
  const { view, staged, account, workspace } = fixture()
  workspace.initialize = async () => { account.token = 'account-34'; workspace.state.currentUserId = '34' }
  view.workspacePayload.value = '{"projects":[]}'
  await view.importWorkspace()
  assert.equal(staged.length, 0)
  assert.equal(view.statusTone.value, 'error')
})

test('transfer prevents duplicate submission and explains unavailable durable storage', async () => {
  let release
  let calls = 0
  const { view } = fixture({ store: {
    state: { currentUserId: '12', localCacheAvailable: false },
    importWorkspaceDraft: () => { calls += 1; return new Promise(resolve => { release = resolve }) }
  } })
  view.workspacePayload.value = '{"projects":[]}'
  const importing = view.importWorkspace()
  await new Promise(resolve => setImmediate(resolve))
  await view.importWorkspace()
  assert.equal(calls, 1)
  assert.equal(view.importing.value, true)
  release(true)
  await importing
  assert.equal(view.importing.value, false)
  assert.equal(view.statusText.value, t('Imported changes are kept only in this page because browser storage is unavailable. Return to chat without closing this page to review them.'))
})
