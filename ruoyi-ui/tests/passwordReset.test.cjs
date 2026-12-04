const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const test = require('node:test')
const compiler = require('vue-template-compiler')

const root = path.resolve(__dirname, '..')
const messages = JSON.parse(fs.readFileSync(path.join(root, 'src/locales/zh-CN.json'), 'utf8'))

function deferred() {
  let resolve
  let reject
  const promise = new Promise((accept, deny) => { resolve = accept; reject = deny })
  return { promise, resolve, reject }
}

function fixture(update = () => Promise.resolve(), validate = () => Promise.resolve(true)) {
  const source = fs.readFileSync(path.join(root, 'src/views/system/user/profile/resetPwd.vue'), 'utf8')
  const script = compiler.parseComponent(source).script.content
    .replace(/^import .*$/gm, '').replace('export default', 'globalThis.component =')
  const calls = { updates: [], messages: [], actions: [], routes: [] }
  const sandbox = {
    t: key => messages[key] || key, passwordRule: {},
    updateUserPwd: (...args) => { calls.updates.push(args); return update(...args) }
  }
  vm.runInNewContext(script, sandbox)
  const state = Object.assign(sandbox.component.data(), {
    $refs: { form: { validate: callback => {
      const result = validate()
      if (callback) result.then(callback)
      return result
    } } },
    $modal: { msgSuccess: message => calls.messages.push(message) },
    $store: { dispatch: action => { calls.actions.push(action); return Promise.resolve() } },
    $router: { replace: route => { calls.routes.push(route); return Promise.resolve() } }
  })
  state.user = { oldPassword: 'synthetic-old', newPassword: 'synthetic-new', confirmPassword: 'synthetic-new' }
  for (const [name, method] of Object.entries(sandbox.component.methods)) state[name] = method.bind(state)
  return { source, state, calls }
}

test('password save locks validation and request, then clears secrets and signs out locally', async () => {
  const validation = deferred()
  const request = deferred()
  const started = deferred()
  const { source, state, calls } = fixture(() => { started.resolve(); return request.promise }, () => validation.promise)
  const first = state.submit()
  const second = state.submit()
  assert.equal(state.submitting, true)
  validation.resolve(true)
  await started.promise
  assert.equal(calls.updates.length, 1)
  assert.deepEqual(calls.updates[0], ['synthetic-old', 'synthetic-new'])
  assert.equal(calls.actions.length, 0)
  request.resolve()
  await first
  await second
  assert.equal(state.user.oldPassword, undefined)
  assert.equal(state.user.newPassword, undefined)
  assert.equal(state.user.confirmPassword, undefined)
  assert.deepEqual(calls.actions, ['FedLogOut'])
  assert.deepEqual(calls.routes, ['/login'])
  assert.equal(calls.messages[0], messages['Password updated. Sign in again.'])
  assert.ok(calls.messages[0])
  assert.equal(state.submitting, false)
  const template = compiler.compile(compiler.parseComponent(source).template.content)
  assert.deepEqual(template.errors, [])
  const walk = node => [node, ...(node.children || []).flatMap(walk)]
  const nodes = walk(template.ast)
  assert.equal(template.ast.attrsMap[':disabled'], 'submitting')
  assert.equal(nodes.find(node => node.tag === 'el-button' && node.attrsMap['@click'] === 'submit').attrsMap[':loading'], 'submitting')
  assert.equal(nodes.find(node => node.tag === 'el-button' && node.attrsMap['@click'] === 'close').attrsMap[':disabled'], 'submitting')
})

test('validation failure permits correction without changing authentication or sending passwords', async () => {
  const { state, calls } = fixture(undefined, () => Promise.reject(new Error('Invalid form')))
  await state.submit()
  assert.equal(state.submitting, false)
  assert.equal(calls.updates.length, 0)
  assert.equal(calls.actions.length, 0)
  assert.equal(calls.routes.length, 0)
  assert.equal(state.user.newPassword, 'synthetic-new')
})

test('request failure keeps editable values and permits a deliberate retry without success feedback', async () => {
  let attempt = 0
  const { state, calls } = fixture(() => ++attempt === 1 ? Promise.reject(new Error('Request failed')) : Promise.resolve())
  await state.submit()
  assert.equal(state.submitting, false)
  assert.equal(state.user.newPassword, 'synthetic-new')
  assert.equal(calls.actions.length, 0)
  assert.equal(calls.messages.length, 0)
  assert.equal(calls.routes.length, 0)
  await state.submit()
  assert.equal(calls.updates.length, 2)
  assert.deepEqual(calls.actions, ['FedLogOut'])
})

test('local sign-out removes token, roles and permissions without a network request', async () => {
  const source = fs.readFileSync(path.join(root, 'src/store/modules/user.js'), 'utf8')
  const parsed = require('@babel/parser').parse(source, { sourceType: 'module' })
  const declaration = parsed.program.body.find(node => node.type === 'VariableDeclaration' && node.declarations[0].id.name === 'user')
  const actions = declaration.declarations[0].init.properties.find(node => node.key.name === 'actions').value.properties
  const action = actions.find(node => node.key.name === 'FedLogOut')
  const commits = []
  let removed = 0
  const sandbox = { removeToken: () => { removed++ } }
  vm.runInNewContext('this.actions = {' + source.slice(action.start, action.end) + '}', sandbox)
  await sandbox.actions.FedLogOut({ commit: (name, value) => commits.push([name, value]) })
  assert.deepEqual(JSON.parse(JSON.stringify(commits)), [['SET_TOKEN', ''], ['SET_ROLES', []], ['SET_PERMISSIONS', []]])
  assert.equal(removed, 1)
})
