const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')

async function loadFormatTime() {
  const messages = JSON.parse(fs.readFileSync(path.join(__dirname, '../src/locales/zh-CN.json'), 'utf8'))
  const translator = fs.readFileSync(path.join(__dirname, '../src/locales/index.js'), 'utf8')
    .replace("import messages from './zh-CN.json'", 'const messages = ' + JSON.stringify(messages))
    .replace(/export /g, '')
  const source = fs.readFileSync(path.join(__dirname, '../src/utils/index.js'), 'utf8')
    .replace("import { t } from '@/locales'", translator)
    .replace("import { parseTime } from './ruoyi'", "const parseTime = (time, option) => option")
  return (await import(`data:text/javascript;base64,${Buffer.from(source).toString('base64')}`)).formatTime
}

test('older dates retain a stable numeric date and time', async () => {
  const formatTime = await loadFormatTime()
  const date = new Date(2020, 0, 2, 3, 4)
  assert.equal(formatTime(date.getTime()), '2020-01-02 03:04')
})

test('relative durations use the Chinese catalog and preserve numeric counts', async context => {
  const messages = JSON.parse(fs.readFileSync(path.join(__dirname, '../src/locales/zh-CN.json'), 'utf8'))
  const formatTime = await loadFormatTime()
  const now = Date.UTC(2026, 11, 3, 12, 0, 0)
  context.mock.method(Date, 'now', () => now)
  assert.equal(formatTime(now - 40 * 1000), messages['{count} minutes ago'].replace('{count}', '1'))
  assert.equal(formatTime(now - 90 * 1000), messages['{count} minutes ago'].replace('{count}', '2'))
  assert.equal(formatTime(now - 45 * 60 * 1000), messages['{count} minutes ago'].replace('{count}', '45'))
  assert.equal(formatTime(now - 45 * 60 * 1000 - 1), messages['{count} minutes ago'].replace('{count}', '46'))
  assert.equal(formatTime(now - 61 * 60 * 1000), messages['{count} hours ago'].replace('{count}', '2'))
  assert.equal(formatTime(now - 25 * 60 * 60 * 1000), messages['1 day ago'])
})
