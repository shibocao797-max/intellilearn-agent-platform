const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const test = require('node:test')
const compiler = require('vue-template-compiler')
const parser = require('@babel/parser')

const root = path.resolve(__dirname, '..')

test('sign-out confirmation localizes its authored dialog title', () => {
  const navbar = fs.readFileSync(path.join(root, 'src/layout/components/Navbar.vue'), 'utf8')
  assert.match(navbar, /this\.\$confirm\(t\('Sign out of your account\?'\), t\('Tips'\),/)
})

test('account menu supports explicit click and Element keyboard interaction without changing identity', () => {
  const navbar = fs.readFileSync(path.join(root, 'src/layout/components/Navbar.vue'), 'utf8')
  const template = compiler.parseComponent(navbar).template.content
  const compiled = compiler.compile(template)
  assert.deepEqual(compiled.errors, [])
  const descendants = node => [node, ...(node.children || []).flatMap(descendants)]
  const account = descendants(compiled.ast).find(node => node.tag === 'el-dropdown' && /avatar-container/.test(node.attrsMap.class))
  assert.equal(account.attrsMap.trigger, 'click')
  assert.equal(account.attrsMap[':tabindex'], '0')
  assert.match(navbar, /{{ nickName }}/)

  const dropdownFile = require.resolve('element-ui/packages/dropdown/src/dropdown.vue')
  const script = compiler.parseComponent(fs.readFileSync(dropdownFile, 'utf8')).script.content
  const parsed = parser.parse(script, { sourceType: 'module', plugins: ['jsx'] })
  const definition = parsed.program.body.find(node => node.type === 'ExportDefaultDeclaration').declaration
  const methods = definition.properties.find(node => node.key.name === 'methods').value.properties
  const names = new Set(['initEvent', 'handleTriggerKeyDown', 'handleClick'])
  const selected = methods.filter(node => names.has(node.key.name)).map(node => script.slice(node.start, node.end))
  const context = {}
  vm.runInNewContext('this.methods = {' + selected.join(',') + '}', context)
  const listeners = {}
  let focused = false
  const trigger = { addEventListener: (event, handler) => { (listeners[event] ||= []).push(handler) } }
  const state = {
    trigger: account.attrsMap.trigger, splitButton: false, visible: false, disabled: false,
    $slots: { default: [{ elm: trigger }] }, dropdownElm: { addEventListener() {} },
    menuItems: [{ focus: () => { focused = true } }],
    show() { this.visible = true }, hide() { this.visible = false },
    removeTabindex() {}, resetTabindex() {}
  }
  for (const [name, method] of Object.entries(context.methods)) state[name] = method.bind(state)
  state.initEvent()
  listeners.click.forEach(handler => handler())
  assert.equal(state.visible, true)
  listeners.click.forEach(handler => handler())
  assert.equal(state.visible, false)
  listeners.keydown.forEach(handler => handler({ keyCode: 13 }))
  assert.equal(state.visible, true)
  listeners.keydown.forEach(handler => handler({ keyCode: 40, preventDefault() {}, stopPropagation() {} }))
  assert.equal(focused, true)
  listeners.keydown.forEach(handler => handler({ keyCode: 27 }))
  assert.equal(state.visible, false)
})
