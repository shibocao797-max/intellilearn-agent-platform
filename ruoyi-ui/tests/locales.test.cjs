const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const test = require('node:test')

const root = path.resolve(__dirname, '..')
const messages = JSON.parse(fs.readFileSync(path.join(root, 'src/locales/zh-CN.json'), 'utf8'))
const source = fs.readFileSync(path.join(root, 'src/locales/index.js'), 'utf8')
  .replace(/import messages from '[^']+'/, '')
  .replace(/export /g, '') + '\nthis.translate = t'
const context = { messages }
vm.runInNewContext(source, context)
const t = context.translate

test('security fence reauthentication errors have reviewed Chinese copy', () => {
  const key = 'Authentication security state changed; sign in again'
  assert.notEqual(t(key), key)
  assert.match(t(key), /[\p{Script=Han}]/u)
})

test('the admin interface defaults to reviewed Simplified Chinese copy', () => {
  assert.equal(t('Sign in'), messages['Sign in'])
  assert.notEqual(t('Sign in'), 'Sign in')
  assert.match(fs.readFileSync(path.join(root, 'src/main.js'), 'utf8'), /locale\/lang\/zh-CN/)
  assert.match(fs.readFileSync(path.join(root, 'public/index.html'), 'utf8'), /lang="zh-CN"/)
})

test('interpolation preserves opaque values without recursively translating or interpreting them', () => {
  const name = '<script>{name}</script> & Ada'
  assert.equal(t('Delete user "{name}"?', { name }), messages['Delete user "{name}"?'].replace('{name}', name))
  assert.equal(t('No catalog entry {count}', { count: 3 }), 'No catalog entry 3')
  assert.equal(t('No catalog entry {count}'), 'No catalog entry {count}')
  assert.equal(t('toString'), 'toString')
  assert.equal(t(null), null)
})

test('authored locale keys are English while user content and machine values are preserved', () => {
  for (const [key, value] of Object.entries(messages)) {
    assert.equal(/[\p{Script=Han}]/u.test(key), false, key)
    assert.equal(typeof value, 'string', key)
    assert.ok(value.trim(), key)
  }
  assert.equal(t('Customer supplied custom title'), 'Customer supplied custom title')
  assert.equal(t('running'), 'running')
  assert.equal(t('system:user:list'), 'system:user:list')
  const chat = fs.readFileSync(path.join(root, 'src/views/edu/chat/index.vue'), 'utf8')
  assert.match(chat, /\{\{ msg\.content \}\}/)
  assert.match(chat, /msg\.role === 'user'/)
  assert.match(chat, /agent\.status === 'running'/)
})

test('import results display untrusted response messages as text', async () => {
  const file = fs.readFileSync(path.join(root, 'src/components/ExcelImportDialog/index.vue'), 'utf8')
  const script = file.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*$/gm, '').replace('export default', 'globalThis.component =')
  const sandbox = { t }
  vm.runInNewContext(script, sandbox)
  const methods = sandbox.component.methods
  const handler = Object.keys(methods).find(key => /this\.\$alert/.test(methods[key].toString()))
  assert.ok(handler)
  let result
  const malicious = '<img src=x onerror=alert(1)>'
  methods[handler].call({
    $alert: (message, title, options) => { result = { message, options } },
    $refs: { upload: { clearFiles() {} } },
    $emit() {}
  }, { msg: malicious })
  assert.equal(result.message, malicious)
  assert.equal(result.options.dangerouslyUseHTMLString, false)
})

test('cron field identifiers and dashboard event values are never translated', () => {
  const cron = fs.readFileSync(path.join(root, 'src/components/Crontab/index.vue'), 'utf8')
  const year = fs.readFileSync(path.join(root, 'src/components/Crontab/year.vue'), 'utf8')
  const panel = fs.readFileSync(path.join(root, 'src/views/dashboard/PanelGroup.vue'), 'utf8')
  assert.match(cron, /\["second", "min", "hour", "month"\]/)
  assert.match(year, /props: \['check', 'month', 'cron'\]/)
  assert.match(panel, /handleSetLineChartData\('messages'\)/)
  const icon = fs.readFileSync(path.join(root, 'src/components/IconSelect/index.vue'), 'utf8')
  assert.match(icon, /class="icon-search" clearable :placeholder="\$t\('Please enter the icon name'\)" @clear="filterIcons" @input="filterIcons"/)
})

test('department data labels remain unchanged while menu permission labels are localized', () => {
  const file = fs.readFileSync(path.join(root, 'src/views/system/role/index.vue'), 'utf8')
  const script = file.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*$/gm, '').replace('export default', 'globalThis.component =')
  const sandbox = { t }
  vm.runInNewContext(script, sandbox)
  const data = sandbox.component.data()
  assert.equal(data.defaultProps.label, 'label')
  assert.equal(data.menuProps.label({ label: 'Users' }), messages.Users)
  assert.equal(data.menuProps.label({ label: 'Private menu name' }), 'Private menu name')
})

test('upload validation localizes authored messages while preserving configured limits and formats', () => {
  const readMethods = relative => {
    const file = fs.readFileSync(path.join(root, relative), 'utf8')
    const script = file.match(/<script>([\s\S]*?)<\/script>/)[1]
      .replace(/^import .*$/gm, '').replace('export default', 'globalThis.component =')
    const sandbox = { t }
    vm.runInNewContext(script, sandbox)
    return sandbox.component.methods
  }
  const file = readMethods('src/components/FileUpload/index.vue')
  const image = readMethods('src/components/ImageUpload/index.vue')
  const editor = readMethods('src/components/Editor/index.vue')
  let message
  const state = {
    fileType: ['png', 'jpg'], fileSize: 3, limit: 2, number: 0,
    $modal: { msgError: text => { message = text }, loading() {} },
    $message: { error: text => { message = text } }
  }
  assert.equal(file.handleBeforeUpload.call(state, { name: 'private.pdf', size: 1 }), false)
  assert.equal(message, t('Unsupported file type. Upload a {formats} file.', { formats: 'png/jpg' }))
  assert.equal(file.handleBeforeUpload.call(state, { name: 'private.png', size: 4 * 1024 * 1024 }), false)
  assert.equal(message, t('Upload file size cannot exceed {size} MB.', { size: 3 }))
  file.handleExceed.call(state)
  assert.equal(message, t('The number of uploaded files cannot exceed {limit}.', { limit: 2 }))
  assert.equal(image.handleBeforeUpload.call(state, { name: 'private.pdf', type: 'application/pdf', size: 1 }), false)
  assert.equal(message, t('Unsupported image type. Upload a {formats} image.', { formats: 'png/jpg' }))
  assert.equal(image.handleBeforeUpload.call(state, { name: 'private.png', type: 'image/png', size: 4 * 1024 * 1024 }), false)
  assert.equal(message, t('Uploaded image size cannot exceed {size} MB.', { size: 3 }))
  assert.equal(editor.handleBeforeUpload.call(state, { type: 'application/pdf', size: 1 }), false)
  assert.equal(message, t('Unsupported image format.'))
  assert.equal(editor.handleBeforeUpload.call(state, { type: 'image/png', size: 4 * 1024 * 1024 }), false)
  assert.equal(message, t('Upload file size cannot exceed {size} MB.', { size: 3 }))
})

test('theme preview accessibility labels use reviewed locale copy', () => {
  const file = fs.readFileSync(path.join(root, 'src/layout/components/Settings/index.vue'), 'utf8')
  assert.match(file, /:alt="\$t\('Dark sidebar theme'\)"/)
  assert.match(file, /:alt="\$t\('Light sidebar theme'\)"/)
  assert.equal((file.match(/:aria-label="\$t\('Selected theme'\)"/g) || []).length, 2)
})
