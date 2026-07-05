import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import router from '@/router'

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 15000
})

// 请求拦截器：注入 token
request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：解包 R<T> = { code, msg, data }
request.interceptors.response.use(
  (response) => {
    const res = response.data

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
    // 业务失败
    if (!response.config.skipErrorHandler) {
      ElMessage.error(res.msg || '请求失败')
    }
    if (res.code === 401) {
      handleUnauthorized()
    }
    return Promise.reject(new Error(res.msg || 'Error'))
  },
  (error) => {
    const status = error.response?.status
    const config = error.config || {}

    if (!config.skipErrorHandler) {
      if (status === 401) {
        handleUnauthorized()
        ElMessage.error('登录已过期，请重新登录')
      } else if (status === 403) {
        ElMessage.error('没有操作权限')
      } else if (status >= 500) {
        ElMessage.error('服务器异常，请稍后重试')
      } else if (error.code === 'ECONNABORTED') {
        ElMessage.error('请求超时，请检查网络')
      } else {
        ElMessage.error(error.response?.data?.msg || error.message || '网络异常')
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
