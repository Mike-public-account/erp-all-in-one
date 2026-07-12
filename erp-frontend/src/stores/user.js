import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('user') || 'null'))

  const isLogin = computed(() => !!token.value)

  function setToken(newToken) {
    // 过滤所有非法字符（保留JWT必需的字符：A-Z, a-z, 0-9, -, _, =, .）
    // 移除空格、控制字符、特殊符号等，防止存储或传递时带入脏字符
    const cleanToken = newToken ? newToken.replace(/[^A-Za-z0-9\-_.=]/g, '') : ''
    token.value = cleanToken
    localStorage.setItem('token', cleanToken)
  }

  function setUserInfo(info) {
    userInfo.value = info
    localStorage.setItem('user', JSON.stringify(info))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  return {
    token,
    userInfo,
    isLogin,
    setToken,
    setUserInfo,
    logout
  }
})
