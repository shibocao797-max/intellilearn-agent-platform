import assert from 'node:assert/strict'
import test from 'node:test'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import { withRequestDeadline } from '../src/services/requestDeadline.js'

function waitUntilAborted(signal) {
  return new Promise((resolve, reject) => {
    signal.addEventListener('abort', () => reject(signal.reason), { once: true })
  })
}

test('a stalled ordinary request has a distinct timeout failure', async () => {
  await assert.rejects(
    withRequestDeadline({ timeoutMs: 10 }, signal => waitUntilAborted(signal)),
    error => error.name === 'TimeoutError' && error.code === 'REQUEST_TIMEOUT'
  )
})

test('a caller cancellation stays cancellation and is not relabelled as timeout', async () => {
  const caller = new AbortController()
  const result = withRequestDeadline({ signal: caller.signal, timeoutMs: 1000 }, signal => waitUntilAborted(signal))
  caller.abort()
  await assert.rejects(result, error => error.name === 'AbortError')
})

test('a caller with a null abort reason still receives a cancellation error', async () => {
  const caller = new AbortController()
  const result = withRequestDeadline({ signal: caller.signal }, signal => waitUntilAborted(signal))
  caller.abort(null)
  await assert.rejects(result, { name: 'AbortError' })
})

test('an already cancelled request never starts the operation', async () => {
  const caller = new AbortController()
  caller.abort()
  let started = false
  await assert.rejects(withRequestDeadline({ signal: caller.signal }, () => { started = true }), { name: 'AbortError' })
  assert.equal(started, false)
})

test('completed operations preserve values and ordinary failures', async () => {
  const value = { code: 200, data: 'unchanged' }
  assert.equal(await withRequestDeadline({}, async () => value), value)
  const failure = new Error('application validation failed')
  await assert.rejects(withRequestDeadline({}, async () => { throw failure }), error => error === failure)
})

test('deadline covers response consumption and does not accept an infinite override', async () => {
  await assert.rejects(withRequestDeadline({ timeoutMs: 10 }, async signal => {
    await Promise.resolve({ status: 200 })
    return waitUntilAborted(signal)
  }), { name: 'TimeoutError' })
  for (const timeoutMs of [0, -1, Infinity, NaN, '100']) {
    await assert.rejects(withRequestDeadline({ timeoutMs }, () => assert.fail('must not start')), { name: 'RangeError' })
  }
})

function loadHttp(fetch) {
  const source = readFileSync(new URL('../src/services/http.js', import.meta.url), 'utf8')
    .replace(/^import .*$/gm, '')
    .replaceAll('import.meta.env.VITE_API_BASE', '"/api"')
    .replace(/^export /gm, '')
  const context = {
    fetch, withRequestDeadline, URL, FormData, AbortController, TextDecoder,
    getToken: () => 'synthetic-token', removeToken() {},
    sanitizeDisplayText: value => value, t: value => value,
    window: { location: { origin: 'http://localhost', pathname: '/chat', search: '', replace() {} } }
  }
  vm.runInNewContext(source, context)
  return context
}

test('JSON, text, and binary helpers all bound the real fetch lifetime', async () => {
  const http = loadHttp((url, options) => waitUntilAborted(options.signal))
  for (const handler of [http.request, http.requestText, http.requestBlob]) {
    await assert.rejects(handler('/slow', { timeoutMs: 10 }), { name: 'TimeoutError', code: 'REQUEST_TIMEOUT' })
  }
})

test('a stalled response body cannot be mistaken for successful empty JSON', async () => {
  const http = loadHttp(async (url, options) => ({
    ok: true, status: 200, headers: new Headers({ 'content-type': 'application/json' }),
    json: () => waitUntilAborted(options.signal)
  }))
  await assert.rejects(http.request('/slow-body', { timeoutMs: 10 }), { name: 'TimeoutError' })
})

test('ordinary request deadline preserves authentication, body, and application failures', async () => {
  let sent
  const http = loadHttp(async (url, options) => {
    sent = { url, ...options }
    return { ok: true, headers: new Headers({ 'content-type': 'application/json' }), json: async () => ({ code: 403, msg: 'Access denied' }) }
  })
  await assert.rejects(http.request('/protected', { method: 'POST', data: { id: 7 } }), /Access denied/)
  assert.equal(sent.headers.Authorization, 'Bearer synthetic-token')
  assert.equal(sent.body, '{"id":7}')
  assert.equal(sent.url, '/api/protected')
})

test('workspace errors preserve only safe numeric protocol fields through request wrappers', async () => {
  const payload = { code: 409, msg: 'private-token in server diagnostics', token: 'private-token', data: { projects: ['private-project'] } }
  const http = loadHttp(async () => ({
    ok: false, status: 409, headers: new Headers({ 'content-type': 'application/json' }), json: async () => payload
  }))
  await assert.rejects(http.request('/edu/workspace', { method: 'PUT', data: {} }), error => {
    assert.equal(error.name, 'WorkspaceApiError')
    assert.equal(error.code, 409)
    assert.equal(error.status, 409)
    assert.equal(error.message, 'The workspace changed on another device. Review before saving.')
    assert.equal(error.response, undefined)
    assert.equal(error.body, undefined)
    assert.equal(JSON.stringify(error).includes('private'), false)
    return true
  })
})

test('workspace errors do not coerce malformed protocol status fields', async () => {
  const http = loadHttp(async () => ({
    ok: false, status: 409, headers: new Headers({ 'content-type': 'application/json' }), json: async () => ({ code: '409', msg: 'Review workspace' })
  }))
  await assert.rejects(http.request('/edu/workspace'), error => error.status === 409 && error.code === null)
})

test('legacy unauthorized workspace responses never retain remote diagnostics', async () => {
  const http = loadHttp(async () => ({
    ok: true, status: 200, headers: new Headers({ 'content-type': 'application/json' }),
    json: async () => ({ code: 401, msg: 'private-server-diagnostics' })
  }))
  await assert.rejects(http.request('/edu/workspace'), error => {
    assert.equal(error.name, 'WorkspaceApiError')
    assert.equal(error.status, 200)
    assert.equal(error.code, 401)
    assert.equal(error.message.includes('private'), false)
    return true
  })
})
