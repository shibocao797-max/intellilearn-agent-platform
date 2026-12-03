import tab from './tab'
import auth from './auth'
import cache from './cache'
import modal from './modal'
import download from './download'

export default {
  install(Vue) {
    // Tab operation
    Vue.prototype.$tab = tab
    // Authentication object
    Vue.prototype.$auth = auth
    // Cache object
    Vue.prototype.$cache = cache
    // Modal box object
    Vue.prototype.$modal = modal
    // Download file
    Vue.prototype.$download = download
  }
}
