import axios from 'axios'
import { useUserStore } from '@/stores/user'
import router from '@/router'
import { ElMessage } from 'element-plus'

// 修复：ElMessage被dialog遮挡问题
// Element Plus的z-index是动态计算的，CSS !important无法覆盖
// 使用JavaScript强制设置更高的z-index
const showMessage = (type, options) => {
  const message = typeof options === 'string' ? options : options.message
  const duration = typeof options === 'string' ? 3000 : (options.duration || 3000)
  
  // 调用Element Plus的消息方法
  ElMessage[type]({
    message: message,
    appendTo: document.body,
    duration: duration,
    onClose: () => {
      // 关闭时不需要额外处理
    }
  })
  
  // 立即修改消息元素的z-index，确保覆盖dialog
  setTimeout(() => {
    const messageElements = document.querySelectorAll('.el-message')
    if (messageElements.length > 0) {
      const latestMessage = messageElements[messageElements.length - 1]
      // 设置z-index确保覆盖dialog
      latestMessage.style.zIndex = '999999'
      // 确保定位正确，不被遮挡
      latestMessage.style.position = 'fixed'
      latestMessage.style.top = '20px'
      latestMessage.style.left = '50%'
      latestMessage.style.transform = 'translateX(-50%)'
    }
  }, 0)
}

function getElMessage() {
  return {
    error: (options) => showMessage('error', options),
    success: (options) => showMessage('success', options),
    warning: (options) => showMessage('warning', options),
    info: (options) => showMessage('info', options)
  }
}

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 15000
})

// 请求拦截器：注入 token
request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      // 再次过滤token，确保发送给后端的token是干净的（不含控制字符、空格等）
      // JWT格式为 header.payload.signature，必须保留点号（.）
      const cleanToken = userStore.token.replace(/[^A-Za-z0-9\-_.=]/g, '')
      config.headers.Authorization = `Bearer ${cleanToken}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：解包 R<T> = { code, msg, data }
request.interceptors.response.use(
  (response) => {
    const res = response.data
    console.log('Response:', response.status, res)

    // 文件流响应（导出 Excel 等）直接放行
    if (response.config.responseType === 'blob' || res instanceof Blob) {
      return response
    }

    if (res.code === undefined) {
      // 非标准 R 包装，原样返回
      return res
    }
    if (res.code === 200) {
      return res.data
    }
    // 业务失败（后端返回 R.fail，code != 200）
    if (!response.config.skipErrorHandler) {
      const msg = res.msg || '请求失败'
      const message = getElMessage()
      if (message && typeof message.error === 'function') {
        message.error({
          message: msg,
          appendTo: document.body,
          duration: 5000
        })
      } else {
        alert(msg)
      }
    }
    if (res.code === 401) {
      handleUnauthorized()
    }
    return Promise.reject(new Error(res.msg || 'Error'))
  },
  (error) => {
    const status = error.response?.status
    const config = error.config || {}
    const errorData = error.response?.data
    console.log('Error response:', status, errorData, error.message)

    if (!config.skipErrorHandler) {
      const message = getElMessage()
      const showError = (msg) => {
        if (message && typeof message.error === 'function') {
          message.error({
            message: msg,
            appendTo: document.body,
            duration: 5000
          })
        } else {
          alert(msg)
        }
      }
      
      if (status === 401) {
        handleUnauthorized()
        showError('登录已过期，请重新登录')
      } else if (status === 403) {
        showError('没有操作权限')
      } else if (status >= 500) {
        // 500 错误优先显示后端返回的具体错误信息
        const msg = errorData?.msg || errorData?.message || '服务器异常，请稍后重试'
        showError(msg)
      } else if (error.code === 'ECONNABORTED') {
        showError('请求超时，请检查网络')
      } else {
        // 其他错误：优先取后端返回的 msg，其次取 error.message
        const msg = errorData?.msg || errorData?.message || error.message || '网络异常'
        showError(msg)
      }
    }
    return Promise.reject(error)
  }
)

function handleUnauthorized() {
  const userStore = useUserStore()
  userStore.logout()
  if (router.currentRoute.value.name !== 'Login') {
    router.push({ name: 'Login', query: { redirect: router.currentRoute.value.fullPath } })
  }
}

export default request
