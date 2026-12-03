const DEFAULT_REQUEST_TIMEOUT_MS = 30000
const MAX_REQUEST_TIMEOUT_MS = 300000

export async function withRequestDeadline(options, operation) {
  const timeoutMs = options.timeoutMs ?? DEFAULT_REQUEST_TIMEOUT_MS
  if (!Number.isFinite(timeoutMs) || timeoutMs <= 0 || timeoutMs > MAX_REQUEST_TIMEOUT_MS) {
    throw new RangeError('Request timeout must be between 1 and 300000 milliseconds')
  }

  const controller = new AbortController()
  const caller = options.signal
  const forwardCancellation = () => controller.abort(caller.reason ?? new DOMException('Request cancelled', 'AbortError'))
  if (caller?.aborted) {
    throw caller.reason ?? new DOMException('Request cancelled', 'AbortError')
  }
  caller?.addEventListener('abort', forwardCancellation, { once: true })

  const timeoutError = new Error('Request timed out. Please try again.')
  timeoutError.name = 'TimeoutError'
  timeoutError.code = 'REQUEST_TIMEOUT'
  const timer = setTimeout(() => controller.abort(timeoutError), timeoutMs)
  try {
    const result = await operation(controller.signal)
    // Body parsers may catch an abort; a partial response must never count as success.
    if (controller.signal.aborted) throw controller.signal.reason
    return result
  } catch (error) {
    if (controller.signal.aborted) throw controller.signal.reason
    throw error
  } finally {
    clearTimeout(timer)
    caller?.removeEventListener('abort', forwardCancellation)
  }
}
