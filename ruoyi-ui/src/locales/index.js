import messages from './zh-CN.json'

// Translate reviewed interface copy only; unknown and user-authored text stays intact.
export function t(source, parameters = {}) {
  if (typeof source !== 'string') return source
  const message = Object.prototype.hasOwnProperty.call(messages, source) ? messages[source] : source
  return message.replace(/\{([A-Za-z][A-Za-z0-9_]*)\}/g, (token, key) =>
    Object.prototype.hasOwnProperty.call(parameters, key) ? String(parameters[key]) : token
  )
}

export const locale = 'zh-CN'
