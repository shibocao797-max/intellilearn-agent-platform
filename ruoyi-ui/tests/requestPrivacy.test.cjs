const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')

function t(message, parameters = {}) {
  const catalogPath = path.join(__dirname, '../src/locales/zh-CN.json')
  const catalog = fs.existsSync(catalogPath) ? JSON.parse(fs.readFileSync(catalogPath, 'utf8')) : {}
  return (catalog[message] || message).replace(/\{(\w+)\}/g, (placeholder, key) => parameters[key] ?? placeholder)
}

function loadInterceptor({ storageDisabled = false } = {}) {
  let time = 1000
  let token = 'test-account-a'
  const stored = new Map([['sessionObj', JSON.stringify({ data: 'legacy-sensitive-value' })], ['unrelated', 'keep']])
  const timers = new Map()
  const logs = []
  let timerId = 0
  let request
  const service = { interceptors: {
    request: { use(handler) { request = handler } },
    response: { use() {} }
  } }
  const source = fs.readFileSync(path.join(__dirname, '../src/utils/request.js'), 'utf8')
    .replace(/^import .*$/gm, '')
    .replace(/export (let|function) /g, '$1 ')
    .replace('export default service', '')
  vm.runInNewContext(source, {
    axios: { defaults: { headers: {} }, create: () => service },
    cache: { session: {
      getJSON: key => stored.has(key) ? JSON.parse(stored.get(key)) : null,
      setJSON: (key, value) => stored.set(key, JSON.stringify(value)),
      remove: key => { if (storageDisabled) throw new Error('Storage disabled'); stored.delete(key) }
    } },
    getToken: () => token,
    process: { env: {} },
    console: { warn: (...args) => logs.push(args), log: (...args) => logs.push(args) },
    Date: class extends Date { constructor() { super(time) } static now() { return time } },
    setTimeout: (callback, delay) => { const id = ++timerId; timers.set(id, { callback, at: time + delay }); return id },
    clearTimeout: id => timers.delete(id),
    Promise, JSON, Error, t
  })
  return {
    request: config => request({ method: 'post', url: '/system/user/profile/updatePwd', headers: {}, ...config }),
    stored, logs,
    setToken(value) { token = value },
    advance(milliseconds) {
      time += milliseconds
      for (const [id, timer] of timers) {
        if (timer.at <= time) { timers.delete(id); timer.callback() }
      }
    }
  }
}

test('sensitive mutation bodies are never persisted and legacy request cache is removed', async () => {
  const client = loadInterceptor()
  await client.request({ data: { oldPassword: 'private-old-value', newPassword: 'private-new-value' } })
  assert.equal(client.stored.has('sessionObj'), false)
  assert.equal(client.stored.get('unrelated'), 'keep')
  assert.doesNotMatch(JSON.stringify([...client.stored]), /private-|legacy-sensitive/)
})

test('duplicate protection still rejects a rapid identical mutation and permits an expired retry', async () => {
  const client = loadInterceptor()
  const config = { data: { userId: 42, status: '1' } }
  await client.request(config)
  await assert.rejects(async () => client.request(config), error => error.message === t('Your request is being processed. Do not submit it again.'))
  client.advance(1001)
  assert.equal((await client.request(config)).data.userId, 42)
})

test('duplicate protection distinguishes users, URLs, changed data, and explicit opt-out', async () => {
  const client = loadInterceptor()
  await client.request({ data: { value: 1 } })
  client.setToken('test-account-b')
  await client.request({ data: { value: 1 } })
  await client.request({ url: '/different', data: { value: 1 } })
  await client.request({ url: '/different', data: { value: 2 } })
  await client.request({ url: '/different', data: { value: 2 }, headers: { repeatSubmit: false } })
  assert.doesNotMatch(JSON.stringify(client.logs), /test-account-/)
})

test('duplicate protection works when browser storage is disabled', async () => {
  const client = loadInterceptor({ storageDisabled: true })
  await client.request({ data: { password: 'private-value' } })
  await assert.rejects(async () => client.request({ data: { password: 'private-value' } }))
  assert.doesNotMatch(JSON.stringify([...client.stored]), /private-value/)
})

test('registration confirmation treats an untrusted username as plain text', async () => {
  const source = fs.readFileSync(path.join(__dirname, '../src/views/register.vue'), 'utf8')
  const script = source.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*$/gm, '').replace('export default', 'globalThis.component =')
  const context = { register: async () => ({}), passwordRule: {}, t }
  vm.runInNewContext(script, context)
  const username = '<img src=x onerror=alert(1)>'
  let notice
  context.component.methods.handleRegister.call({
    $t: t, registerForm: { username },
    $refs: { registerForm: { validate: callback => callback(true) } },
    $alert: (message, title, options) => { notice = { message, options }; return Promise.resolve() },
    $router: { push() {} }
  })
  await new Promise(resolve => setImmediate(resolve))
  assert.ok(notice)
  assert.notEqual(notice.options.dangerouslyUseHTMLString, true)
  assert.ok(notice.message.includes(username))
})

test('password reset confirmation never echoes a password and uses a password input', async () => {
  const source = fs.readFileSync(path.join(__dirname, '../src/views/system/user/index.vue'), 'utf8')
  const script = source.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*$/gm, '').replace('export default', 'globalThis.component =')
  let message
  let promptOptions
  const context = {
    resetUserPwd: async () => ({}), passwordRule: {}, treeselect: {},
    Treeselect: {}, TreePanel: {}, ExcelImportDialog: {}, UserViewDrawer: {},
    require: () => ({}),
    console, t
  }
  vm.runInNewContext(script, context)
  context.component.methods.handleResetPwd.call({
    pwdPromptValidator() {},
    $t: t,
    $prompt: (text, title, options) => { promptOptions = options; return Promise.resolve({ value: 'private-reset-value' }) },
    $modal: { msgSuccess: value => { message = value } }
  }, { userId: 42, userName: 'test-user' })
  await new Promise(resolve => setImmediate(resolve))
  assert.equal(promptOptions.inputType, 'password')
  assert.equal(message, t('Password updated successfully.'))
  assert.doesNotMatch(message, /private-reset-value/)
})
