<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

function goBack() {
  router.back()
}

function goHome() {
  if (userStore.token) {
    router.push('/dashboard')
  } else {
    router.push('/login')
  }
}
</script>

<template>
  <div class="not-found">
    <div class="nf-code">404</div>
    <div class="nf-text">页面不存在</div>
    <div class="nf-buttons">
      <el-button @click="goBack">返回上一页</el-button>
      <el-button type="primary" @click="goHome">返回首页</el-button>
    </div>
  </div>
</template>

<style scoped>
.not-found {
  height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  background-color: var(--bg-base);
}

.nf-code {
  font-size: 96px;
  font-weight: 700;
  color: var(--color-primary);
  line-height: 1;
}

.nf-text {
  font-size: 16px;
  color: var(--text-secondary);
  margin-bottom: 12px;
}
</style>
