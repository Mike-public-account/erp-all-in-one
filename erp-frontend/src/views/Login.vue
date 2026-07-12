<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'
import { login } from '@/api/auth'
import { initPermission } from '@/router/permission'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const permissionStore = usePermissionStore()

const loginFormRef = ref(null)
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  if (!loginFormRef.value) return
  await loginFormRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const token = await login({ ...loginForm })
      userStore.setToken(token)
      // 加载权限并注册动态路由
      await initPermission()
      userStore.setUserInfo({ username: loginForm.username })
      ElMessage.success('登录成功')
      
      // 跳转到用户有权限的第一个页面（忽略redirect，确保跳转有效页面）
      const accessibleRoutes = permissionStore.accessibleRoutes
      if (accessibleRoutes.length > 0) {
        const firstRoutePath = accessibleRoutes[0].path
        router.push(firstRoutePath)
      } else {
        ElMessage.warning('当前用户暂无可用菜单权限，请联系管理员')
        router.push('/dashboard')
      }
    } catch (e) {
      // 错误信息已由 request 拦截器弹窗
    } finally {
      loading.value = false
    }
  })
}
</script>

<template>
  <div class="login-page">
    <div class="login-bg">
      <div class="bg-grid"></div>
      <div class="bg-glow"></div>
    </div>

    <div class="login-card">
      <div class="login-header">
        <el-icon :size="32" color="#3b82f6"><Cpu /></el-icon>
        <h1 class="login-title">ERP 进销存管理系统</h1>
        <p class="login-subtitle">Supply Chain & Inventory Platform</p>
      </div>

      <el-form
        ref="loginFormRef"
        :model="loginForm"
        :rules="rules"
        size="large"
        class="login-form"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            clearable
          >
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
            clearable
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="login-footer">
        <span>© 2026 ERP Inventory System</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  position: relative;
  width: 100%;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--bg-base);
  overflow: hidden;
}

.login-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
}

.bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(59, 130, 246, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(59, 130, 246, 0.06) 1px, transparent 1px);
  background-size: 40px 40px;
  mask-image: radial-gradient(ellipse at center, #000 30%, transparent 75%);
}

.bg-glow {
  position: absolute;
  width: 600px;
  height: 600px;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  background: radial-gradient(circle, rgba(59, 130, 246, 0.18) 0%, transparent 60%);
  filter: blur(40px);
}

.login-card {
  position: relative;
  z-index: 1;
  width: 400px;
  max-width: 90vw;
  background-color: var(--bg-surface);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 36px 32px 24px;
  box-shadow: var(--shadow-lg);
  backdrop-filter: blur(8px);
}

.login-header {
  text-align: center;
  margin-bottom: 28px;
}

.login-title {
  margin: 12px 0 4px;
  font-size: 20px;
  font-weight: 600;
  color: var(--text-primary);
  letter-spacing: 0.5px;
}

.login-subtitle {
  margin: 0;
  font-size: 12px;
  color: var(--text-tertiary);
  letter-spacing: 1px;
}

.login-form {
  margin-bottom: 8px;
}

.login-btn {
  width: 100%;
  background-color: var(--color-primary);
  border-color: var(--color-primary);
}

.login-btn:hover {
  background-color: var(--color-primary-hover);
  border-color: var(--color-primary-hover);
}

.login-footer {
  text-align: center;
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 16px;
}
</style>
