export function resolvePlanAction(item) {
  const text = `${item?.title || ''} ${item?.description || ''}`.toLowerCase()
  if (/practice|diagnos|exercise|quiz|\u7ec3\u4e60|\u8bca\u65ad/.test(text)) {
    return { type: 'route', route: '/quiz', label: 'Open practice', icon: 'quiz' }
  }
  if (/learning goal|conversation|chat|\u5b66\u4e60\u76ee\u6807|\u5bf9\u8bdd/.test(text)) {
    return { type: 'route', route: '/chat', label: 'Open chat', icon: 'chat' }
  }
  if (/profile|review|update|refresh|\u753b\u50cf|\u590d\u76d8|\u66f4\u65b0/.test(text)) {
    return { type: 'refresh', label: 'Refresh profile', icon: 'refresh' }
  }
  return null
}
