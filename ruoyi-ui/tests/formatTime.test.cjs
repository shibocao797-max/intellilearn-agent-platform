const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')

async function loadFormatTime() {
  const source = fs.readFileSync(path.join(__dirname, '../src/utils/index.js'), 'utf8')
    .replace("import { parseTime } from './ruoyi'", "const parseTime = (time, option) => option")
  return (await import(`data:text/javascript;base64,${Buffer.from(source).toString('base64')}`)).formatTime
}

test('older dates use a stable English-readable date and time', async () => {
  const formatTime = await loadFormatTime()
  const date = new Date(2020, 0, 2, 3, 4)
  assert.equal(formatTime(date.getTime()), '2020-01-02 03:04')
})

test('relative durations include spaces and singular units', async () => {
  const formatTime = await loadFormatTime()
  const now = Date.now()
  assert.equal(formatTime(now - 40 * 1000), '1 minute ago')
  assert.equal(formatTime(now - 90 * 1000), '2 minutes ago')
  assert.equal(formatTime(now - 45 * 60 * 1000), '45 minutes ago')
  assert.equal(formatTime(now - 61 * 60 * 1000), '2 hours ago')
  assert.equal(formatTime(now - 25 * 60 * 60 * 1000), '1 day ago')
})
