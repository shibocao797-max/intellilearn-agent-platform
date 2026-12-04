import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import test from 'node:test'
import { APP_LOCALE, t } from '../src/locales/index.js'

const catalogSource = readFileSync(new URL('../src/locales/zh-CN.json', import.meta.url), 'utf8')
const messages = JSON.parse(catalogSource)

test('security fence reauthentication errors have reviewed Chinese copy', () => {
  const key = 'Authentication security state changed; sign in again'
  assert.notEqual(t(key), key)
  assert.match(t(key), /[\p{Script=Han}]/u)
})

test('student messages use Simplified Chinese and preserve interpolation data', () => {
  assert.equal(APP_LOCALE, 'zh-CN')
  assert.equal(t('Sign in'), messages['Sign in'])
  const project = '<project name>'
  assert.equal(t('New session in {0}', [project]), messages['New session in {0}'].replace('{0}', project))
  assert.equal(t('Unknown provider value'), 'Unknown provider value')
})

test('catalog entries are text and retain every interpolation slot', () => {
  for (const [key, value] of Object.entries(messages)) {
    assert.equal(typeof value, 'string', key)
    assert.ok(value.trim(), key)
    const slots = text => [...text.matchAll(/\{([\w]+)\}/g)].map(match => match[1]).sort()
    assert.deepEqual(slots(value), slots(key), key)
    assert.equal(/<\/?(?:script|iframe|img|style|a)\b/i.test(value), false, key)
  }
})

test('the flat message catalog never silently overrides duplicate keys', () => {
  const keys = catalogSource.split(/\r?\n/).flatMap(line => {
    const match = line.match(/^\s*("(?:\\.|[^"\\])*")\s*:/)
    return match ? [JSON.parse(match[1])] : []
  })
  assert.equal(keys.length, Object.keys(messages).length)
  assert.equal(new Set(keys).size, keys.length)
})
