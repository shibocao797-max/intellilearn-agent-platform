import { getToken, removeToken } from '@/services/storage'
import { sanitizeDisplayText } from '@/utils/format'
import { t } from '@/locales/index'
import { withRequestDeadline } from './requestDeadline'

const API_BASE = import.meta.env.VITE_API_BASE || '/dev-api'

export class WorkspaceApiError extends Error {
  constructor(code, status) {
    const safeCode = Number.isInteger(code) && code >= 100 && code <= 599 ? code : null
    const safeStatus = Number.isInteger(status) && status >= 100 && status <= 599 ? status : null
    const message = safeCode === 409 && safeStatus === 409
      ? t('The workspace changed on another device. Review before saving.')
      : safeCode === 428 && safeStatus === 428
        ? t('A workspace revision is required. Reload before saving.')
        : t('Your latest changes have not been synced. Retry synchronization.')
    super(sanitizeDisplayText(message))
    this.name = 'WorkspaceApiError'
    this.code = safeCode
    this.status = safeStatus
  }
}

function requestError(path, payload, status, fallback) {
  // Workspace messages are controlled locally; remote diagnostics never enter recovery errors.
  return path === '/edu/workspace'
    ? new WorkspaceApiError(payload?.code, status)
    : new Error(normalizeError(payload, fallback))
}

function buildUrl(path, params) {
  const url = path.startsWith('http') ? new URL(path) : new URL(`${API_BASE}${path}`, window.location.origin)
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      url.searchParams.set(key, value)
    }
  })
  return path.startsWith('http') ? url.toString() : `${url.pathname}${url.search}`
}

function normalizeError(payload, fallback) {
  if (payload && typeof payload === 'object') {
    return sanitizeDisplayText(t(payload.msg || payload.message || fallback))
  }
  return sanitizeDisplayText(t(fallback))
}

function redirectToLogin() {
  removeToken()
  if (window.location.pathname === '/login') return

  const currentPath = `${window.location.pathname}${window.location.search}`
  const loginUrl = `/login?redirect=${encodeURIComponent(currentPath)}`
  window.location.replace(loginUrl)
}

async function ordinaryRequest(path, options, handler) {
  try {
    return await withRequestDeadline(options, signal => handler(path, { ...options, signal }))
  } catch (error) {
    if (error?.code === 'REQUEST_TIMEOUT') error.message = t('Request timed out. Please try again.')
    throw error
  }
}

export function request(path, options = {}) {
  return ordinaryRequest(path, options, requestJson)
}

async function requestJson(path, options) {
  const method = options.method || 'GET'
  const headers = { ...(options.headers || {}) }
  const token = getToken()

  if (options.auth !== false && token) {
    headers.Authorization = `Bearer ${token}`
  }

  let body
  if (options.data !== undefined) {
    if (options.data instanceof FormData) {
      body = options.data
    } else {
      headers['Content-Type'] = headers['Content-Type'] || 'application/json;charset=utf-8'
      body = JSON.stringify(options.data)
    }
  }

  const response = await fetch(buildUrl(path, options.params), {
    method,
    headers,
    body,
    signal: options.signal
  })

  const contentType = response.headers.get('content-type') || ''
  const payload = contentType.includes('application/json')
    ? await response.json().catch(() => ({}))
    : await response.text()

  if (!response.ok) {
    if (response.status === 401) redirectToLogin()
    throw requestError(path, payload, response.status, t('Interface request failed: {status}', { status: response.status }))
  }

  if (payload && typeof payload === 'object') {
    const code = payload.code ?? 200
    if (code === 401) {
      redirectToLogin()
      if (path === '/edu/workspace') throw requestError(path, payload, response.status)
      throw new Error(sanitizeDisplayText(t(payload.msg || 'Login status has expired')))
    }
    if (code !== 200) {
      throw requestError(path, payload, response.status, 'The interface returns an exception')
    }
  }

  return payload
}

export function requestText(path, options = {}) {
  return ordinaryRequest(path, options, requestTextBody)
}

async function requestTextBody(path, options) {
  const headers = { ...(options.headers || {}) }
  const token = getToken()
  if (options.auth !== false && token) {
    headers.Authorization = `Bearer ${token}`
  }
  const response = await fetch(buildUrl(path, options.params), {
    method: options.method || 'GET',
    headers,
    signal: options.signal
  })
  const text = await response.text()
  if (!response.ok) {
    if (response.status === 401) redirectToLogin()
    throw new Error(sanitizeDisplayText(t(text || t('Interface request failed: {status}', { status: response.status }))))
  }
  return text
}

export function requestBlob(path, options = {}) {
  return ordinaryRequest(path, options, requestBlobBody)
}

async function requestBlobBody(path, options) {
  const headers = { ...(options.headers || {}) }
  const token = getToken()
  if (options.auth !== false && token) {
    headers.Authorization = `Bearer ${token}`
  }
  const response = await fetch(buildUrl(path, options.params), {
    method: options.method || 'GET',
    headers,
    signal: options.signal
  })
  if (!response.ok) {
    const contentType = response.headers.get('content-type') || ''
    const payload = contentType.includes('application/json')
      ? await response.json().catch(() => ({}))
      : await response.text()
    if (response.status === 401) redirectToLogin()
    throw requestError(path, payload, response.status, t('Interface request failed: {status}', { status: response.status }))
  }
  return response.blob()
}

export function streamRequest(path, data, handlers = {}) {
  const controller = new AbortController()
  const headers = { 'Content-Type': 'application/json;charset=utf-8' }
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  const promise = fetch(buildUrl(path), {
    method: 'POST',
    headers,
    body: JSON.stringify(data || {}),
    signal: controller.signal
  }).then(async response => {
    if (!response.ok) {
      if (response.status === 401) redirectToLogin()
      throw new Error(t('SSE Request failed: {status}', { status: response.status }))
    }
    if (!response.body?.getReader) throw new Error(t('The current browser does not support streaming reading'))
    handlers.onAccepted?.()

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    const dispatch = block => {
      if (!block.trim()) return
      let eventName = 'message'
      const dataLines = []
      block.split(/\r?\n/).forEach(line => {
        if (line.startsWith('event:')) eventName = line.slice(6).trim()
        if (line.startsWith('data:')) dataLines.push(line.slice(5).replace(/^ /, ''))
      })
      handlers.onEvent?.(eventName, dataLines.join('\n'))
    }

    while (true) {
      const { done, value } = await reader.read()
      if (done) {
        if (buffer.trim()) dispatch(buffer)
        handlers.onDone?.()
        return
      }
      buffer += decoder.decode(value, { stream: true })
      const blocks = buffer.split(/\r?\n\r?\n/)
      buffer = blocks.pop() || ''
      blocks.forEach(dispatch)
    }
  }).catch(error => {
    if (error.name !== 'AbortError') handlers.onError?.(error)
  })

  return {
    controller,
    promise,
    abort: () => controller.abort()
  }
}
