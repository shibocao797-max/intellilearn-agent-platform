import axios from 'axios'
import { Notification, MessageBox, Message, Loading } from 'element-ui'
import store from '@/store'
import { getToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { tansParams, blobValidate } from "@/utils/ruoyi"
import cache from '@/plugins/cache'
import { saveAs } from 'file-saver'
import { t } from '@/locales'

let downloadLoadingInstance
let recentSubmission = null
let submissionExpiry

// Older clients persisted complete request bodies, including password changes.
try {
  cache.session.remove('sessionObj')
} catch {
  // Storage may be disabled; duplicate protection does not depend on it.
}
// Whether to display re-login
export let isRelogin = { show: false }

axios.defaults.headers['Content-Type'] = 'application/json;charset=utf-8'
// Create axios Example
const service = axios.create({
  // axios The requested configuration has baseURL Options，indicates a request URL Public part
  baseURL: process.env.VUE_APP_BASE_API,
  // timeout
  timeout: 10000
})

// request Interceptor
service.interceptors.request.use(config => {
  // Whether setting is required token
  const isToken = (config.headers || {}).isToken === false
  // Is it necessary to prevent repeated submission of data?
  const isRepeatSubmit = (config.headers || {}).repeatSubmit === false
  // Interval time(ms)，Anything less than this time will be considered a duplicate submission
  const configuredInterval = Number((config.headers || {}).interval)
  const interval = configuredInterval > 0 ? Math.min(configuredInterval, 60000) : 1000
  const token = getToken()
  if (token && !isToken) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  // get Request mapping params Parameters
  if (config.method === 'get' && config.params) {
    let url = config.url + '?' + tansParams(config.params)
    url = url.slice(0, -1)
    config.params = {}
    config.url = url
  }
  if (!isRepeatSubmit && (config.method === 'post' || config.method === 'put')) {
    const requestObj = {
      url: config.url,
      data: typeof config.data === 'object' ? JSON.stringify(config.data) : config.data,
      time: Date.now(),
      token: token || ''
    }
    const requestSize = JSON.stringify(requestObj).length
    const limitSize = 5 * 1024 * 1024
    if (requestSize >= limitSize) {
      console.warn(`[${config.url}]: ` + 'Requested data size exceeds allowed 5M Restrictions，Unable to perform anti-duplicate submission verification。')
      return config
    }
    if (recentSubmission && recentSubmission.token === requestObj.token &&
        recentSubmission.url === requestObj.url && recentSubmission.data === requestObj.data &&
        requestObj.time - recentSubmission.time < interval) {
      return Promise.reject(new Error(t('Your request is being processed. Do not submit it again.')))
    }
    recentSubmission = requestObj
    clearTimeout(submissionExpiry)
    submissionExpiry = setTimeout(() => { recentSubmission = null }, interval)
  }
  return config
}, error => {
  return Promise.reject(error)
})

// Response interceptor
service.interceptors.response.use(res => {
  // If the status code is not set, the default success status is
  const code = res.data.code || 200
  // Get error information
  const msg = t(errorCode[code] || res.data.msg || errorCode['default'])
  // Binary data is returned directly
  if (res.request.responseType === 'blob' || res.request.responseType === 'arraybuffer') {
    return res.data
  }
  if (code === 401) {
    if (!isRelogin.show) {
      isRelogin.show = true
      MessageBox.confirm(t('Your session has expired. Sign in again to continue, or stay on this page.'), t('Notice'), { confirmButtonText: t('Log in again'), cancelButtonText: t('Cancel'), type: 'warning' }).then(() => {
        isRelogin.show = false
        store.dispatch('LogOut').then(() => {
          location.href = '/index'
        })
      }).catch(() => {
        isRelogin.show = false
      })
    }
    return Promise.reject(new Error(t('Your session is invalid or expired. Sign in again.')))
  } else if (code === 500) {
    Message({ message: msg, type: 'error' })
    return Promise.reject(new Error(msg))
  } else if (code === 601) {
    Message({ message: msg, type: 'warning' })
    return Promise.reject('error')
  } else if (code !== 200) {
    Notification.error({ title: msg })
    return Promise.reject('error')
  } else {
    return res.data
  }
},
error => {
  let message = error?.message || 'The request could not be completed. Please try again.'
  if (message == "Network Error") {
    message = "Backend interface connection abnormality"
  } else if (message.includes("timeout")) {
    message = "System interface request timeout"
  } else if (message.includes("Request failed with status code")) {
    message = t('Request failed with HTTP status {status}.', { status: message.slice(-3) })
  }
  Message({ message: t(message), type: 'error', duration: 5 * 1000 })
  return Promise.reject(error)
}
)

// Universal download method
export function download(url, params, filename, config) {
  downloadLoadingInstance = Loading.service({ text: t('Downloading...'), spinner: "el-icon-loading", background: "rgba(0, 0, 0, 0.7)", })
  return service.post(url, params, {
    transformRequest: [(params) => { return tansParams(params) }],
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    responseType: 'blob',
    ...config
  }).then(async (data) => {
    const isBlob = blobValidate(data)
    if (isBlob) {
      const blob = new Blob([data])
      saveAs(blob, filename)
    } else {
      const resText = await data.text()
      const rspObj = JSON.parse(resText)
      const errMsg = errorCode[rspObj.code] || rspObj.msg || errorCode['default']
      Message.error(t(errMsg))
    }
    downloadLoadingInstance.close()
  }).catch((r) => {
    Message.error(t('Download failed. Contact your administrator.'))
    downloadLoadingInstance.close()
  })
}

export default service
