const LOCK_KEY = 'screen-lock'
const LOCK_PATH_KEY = 'screen-lock-path'

const lock = {
  namespaced: true,
  state: {
    isLock: JSON.parse(localStorage.getItem(LOCK_KEY) || 'false'),
    lockPath: localStorage.getItem(LOCK_PATH_KEY) || '/index'
  },
  mutations: {
    SET_LOCK(state, status) {
      state.isLock = status
      localStorage.setItem(LOCK_KEY, JSON.stringify(status))
    },
    SET_LOCK_PATH(state, path) {
      state.lockPath = path
      localStorage.setItem(LOCK_PATH_KEY, path)
    }
  },
  actions: {
    // Lock screen，Also record the current path
    lockScreen({ commit }, currentPath) {
      commit('SET_LOCK_PATH', currentPath || '/index')
      commit('SET_LOCK', true)
    },
    // Unlock screen，Clear path
    unlockScreen({ commit }) {
      commit('SET_LOCK', false)
      commit('SET_LOCK_PATH', '/index')
    }
  }
}

export default lock
