import axios from 'axios'
import { Notification, MessageBox, Message, Loading } from 'element-ui'
import store from '@/store'
import { getToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { tansParams, blobValidate } from "@/utils/ruoyi"
import cache from '@/plugins/cache'
import { saveAs } from 'file-saver'

let downloadLoadingInstance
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
  const interval = (config.headers || {}).interval || 1000
  if (getToken() && !isToken) {
    config.headers['Authorization'] = 'Bearer ' + getToken() // Let each request carry custom token Please modify it according to the actual situation.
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
      time: new Date().getTime()
    }
    const requestSize = Object.keys(JSON.stringify(requestObj)).length // Request data size
    const limitSize = 5 * 1024 * 1024 // Limit stored data 5M
    if (requestSize >= limitSize) {
      console.warn(`[${config.url}]: ` + 'Requested data size exceeds allowed 5M Restrictions，Unable to perform anti-duplicate submission verification。')
      return config
    }
    const sessionObj = cache.session.getJSON('sessionObj')
    if (sessionObj === undefined || sessionObj === null || sessionObj === '') {
      cache.session.setJSON('sessionObj', requestObj)
    } else {
      const s_url = sessionObj.url                  // Request address
      const s_data = sessionObj.data                // Request data
      const s_time = sessionObj.time                // Request time
      if (s_data === requestObj.data && requestObj.time - s_time < interval && s_url === requestObj.url) {
        const message = 'Your request is being processed. Do not submit it again.'
        console.warn(`[${s_url}]: ` + message)
        return Promise.reject(new Error(message))
      } else {
        cache.session.setJSON('sessionObj', requestObj)
      }
    }
  }
  return config
}, error => {
  console.log(error)
  Promise.reject(error)
})

// Response interceptor
service.interceptors.response.use(res => {
  // If the status code is not set, the default success status is
  const code = res.data.code || 200
  // Get error information
  const msg = errorCode[code] || res.data.msg || errorCode['default']
  // Binary data is returned directly
  if (res.request.responseType === 'blob' || res.request.responseType === 'arraybuffer') {
    return res.data
  }
  if (code === 401) {
    if (!isRelogin.show) {
      isRelogin.show = true
      MessageBox.confirm('Your session has expired. Sign in again to continue, or stay on this page.', 'Notice', { confirmButtonText: 'Log in again', cancelButtonText: 'Cancel', type: 'warning' }).then(() => {
        isRelogin.show = false
        store.dispatch('LogOut').then(() => {
          location.href = '/index'
        })
      }).catch(() => {
        isRelogin.show = false
      })
    }
    return Promise.reject('Your session is invalid or expired. Sign in again.')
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
  console.log('err' + error)
  let { message } = error
  if (message == "Network Error") {
    message = "Backend interface connection abnormality"
  } else if (message.includes("timeout")) {
    message = "System interface request timeout"
  } else if (message.includes("Request failed with status code")) {
    message = "System interface" + message.slice(-3) + "Exception"
  }
  Message({ message: message, type: 'error', duration: 5 * 1000 })
  return Promise.reject(error)
}
)

// Universal download method
export function download(url, params, filename, config) {
  downloadLoadingInstance = Loading.service({ text: "Downloading...", spinner: "el-icon-loading", background: "rgba(0, 0, 0, 0.7)", })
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
      Message.error(errMsg)
    }
    downloadLoadingInstance.close()
  }).catch((r) => {
    console.error(r)
    Message.error('Download failed. Contact your administrator.')
    downloadLoadingInstance.close()
  })
}

export default service
