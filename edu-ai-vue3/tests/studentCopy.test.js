import assert from 'node:assert/strict'
import { readFileSync, readdirSync } from 'node:fs'
import { createRequire } from 'node:module'
import path from 'node:path'
import test from 'node:test'
import { fileURLToPath } from 'node:url'
import vm from 'node:vm'
import { t } from '../src/locales/index.js'

const require = createRequire(new URL('../package.json', import.meta.url))
const { parse: parseSfc } = require('@vue/compiler-sfc')
const { baseParse, parserOptions } = require('@vue/compiler-dom')
const { parse } = require('@babel/parser')

function scriptOf(relativePath) {
  const source = readFileSync(new URL(relativePath, import.meta.url), 'utf8')
  return parseSfc(source).descriptor.scriptSetup.content
}

function callbackOf(source, name) {
  const ast = parse(source, { sourceType: 'module' })
  for (const statement of ast.program.body) {
    const declaration = statement.declarations?.find(item => item.id.name === name)
    if (!declaration) continue
    const callback = declaration.init.arguments[0]
    return source.slice(callback.start, callback.end)
  }
  throw new Error(`Missing callback: ${name}`)
}

const announcementCallback = callbackOf(scriptOf('../src/components/AppShell.vue'), 'taskStatusAnnouncement')
const formatSource = readFileSync(new URL('../src/utils/format.js', import.meta.url), 'utf8')
  .replace(/^import .*$/gm, '').replace(/^export /gm, '')
const formatContext = vm.createContext({ t })
vm.runInContext(formatSource, formatContext)

function announce(task) {
  return vm.runInNewContext(`(${announcementCallback})()`, {
    t, announcementTask: { value: task }, taskRuntime: { state: { connectionStatus: 'connected' } },
    sanitizeDisplayText: formatContext.sanitizeDisplayText
  })
}

test('task failure announcements use machine status and retain safe failure detail', () => {
  for (const status of ['FAILED', 'ERROR']) {
    const message = announce({ taskId: '12345678-rest', status, error: 'Safe failure detail' })
    assert.ok(message.includes(t('Failed')), status)
    assert.ok(message.includes('Safe failure detail'), status)
  }
  assert.equal(announce({ taskId: '12345678', status: 'RUNNING', error: 'Stale error' }).includes('Stale error'), false)
  assert.equal(announce({ taskId: '12345678', status: 'FAILED' }).includes('undefined'), false)
  assert.ok(announce({ taskId: '12345678', status: 'CUSTOM' }).includes(t('Status updated')))
})

test('structured resource pack labels are localized while opaque resource types are preserved', () => {
  const message = formatContext.formatStructuredResourceText({ packageSummary: { resourceCount: 2, resourceTypes: ['OpaqueType'] } })
  assert.ok(message.includes(t('{0} items', [2])))
  assert.ok(message.includes(t(', contains {0}', ['OpaqueType'])))
  assert.equal(message.includes('2 items'), false)
})

test('logout Escape preserves active IME composition', () => {
  const source = scriptOf('../src/views/SettingsView.vue')
  const ast = parse(source, { sourceType: 'module' })
  const declaration = ast.program.body.find(item => item.type === 'FunctionDeclaration' && item.id.name === 'handleLogoutDialogKeydown')
  let cancels = 0
  let prevented = 0
  const handler = vm.runInNewContext(`(${source.slice(declaration.start, declaration.end)})`, { cancelLogout: () => { cancels += 1 } })
  const event = overrides => ({ key: 'Escape', preventDefault: () => { prevented += 1 }, ...overrides })
  handler(event({ isComposing: true }))
  handler(event({ keyCode: 229 }))
  assert.equal(cancels, 0)
  assert.equal(prevented, 0)
  handler(event({}))
  assert.equal(cancels, 1)
  assert.equal(prevented, 1)
})

test('recovery durability warning remains in the visible workspace outside mobile navigation', () => {
  const source = readFileSync(new URL('../src/components/AppShell.vue', import.meta.url), 'utf8')
  const ast = baseParse(parseSfc(source).descriptor.template.content, parserOptions)
  const warnings = []
  const warningKey = 'Browser storage is unavailable. Keep this page open; a recovery copy cannot survive closing it.'
  function visit(node, ancestors = []) {
    const inDialog = ancestors.some(ancestor => ancestor.props?.some(prop =>
      prop.type === 6 && prop.name === 'role' && prop.value?.content === 'dialog'
    ))
    if (node.type === 5 && node.content.content.includes(warningKey) && !inDialog) {
      warnings.push({ node: ancestors.at(-1), ancestors })
    }
    for (const child of node.children || []) visit(child, [...ancestors, node])
  }
  visit(ast)
  assert.equal(warnings.length, 1, 'Render one warning to avoid duplicate live announcements')
  const { node, ancestors } = warnings[0]
  const attribute = name => node.props.find(prop => prop.type === 6 && prop.name === name)?.value?.content
  assert.equal(attribute('role'), 'status')
  assert.equal(attribute('aria-live'), 'polite')
  assert.equal(ancestors.some(ancestor => ancestor.tag === 'aside'), false, 'Closed mobile navigation is inert')
  assert.ok(ancestors.some(ancestor => ancestor.props?.some(prop =>
    prop.type === 6 && prop.name === 'class' && prop.value?.content.split(/\s+/).includes('workspace')
  )), 'Keep the warning in the visible workspace shell')
})

test('Vue templates contain no authored English text fragments outside catalog calls', () => {
  const root = fileURLToPath(new URL('../src/', import.meta.url))
  const leftovers = []
  function inspect(directory) {
    for (const entry of readdirSync(directory, { withFileTypes: true })) {
      const file = path.join(directory, entry.name)
      if (entry.isDirectory()) { inspect(file); continue }
      if (!file.endsWith('.vue')) continue
      const template = parseSfc(readFileSync(file, 'utf8')).descriptor.template
      if (!template) continue
      const ast = baseParse(template.content, parserOptions)
      function visit(node, parent) {
        if (node.type === 2) {
          const text = node.content.trim()
          const icon = parent?.props?.some(item => item.name === 'class' && item.value?.content.includes('material-symbols-outlined'))
          if (!icon && /[A-Za-z]{2,}/.test(text) && !['IntelliLearn', 'ID'].includes(text)) leftovers.push(`${entry.name}: ${text}`)
        }
        for (const child of node.children || []) visit(child, node)
      }
      visit(ast)
    }
  }
  inspect(root)
  assert.deepEqual(leftovers, [])
})
