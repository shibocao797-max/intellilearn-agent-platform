import messages from './zh-CN.json' with { type: 'json' }

export const APP_LOCALE = 'zh-CN'

export function t(message, parameters = {}) {
  const translated = Object.prototype.hasOwnProperty.call(messages, message) ? messages[message] : message
  return translated.replace(/\{([\w]+)\}/g, (placeholder, key) => {
    const value = parameters[key]
    return value === undefined || value === null ? placeholder : String(value)
  })
}

export function installLocale(app) {
  app.config.globalProperties.$t = t
  document.documentElement.lang = APP_LOCALE
}
