import store from '@/store'
import defaultSettings from '@/settings'
import { t } from '@/locales'

/**
 * Dynamically modify the title
 */
export function useDynamicTitle() {
  if (store.state.settings.dynamicTitle) {
    document.title = t(store.state.settings.title) + ' - ' + t(defaultSettings.title)
  } else {
    document.title = t(defaultSettings.title)
  }
}
