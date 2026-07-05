<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const permissionStore = usePermissionStore()

const menus = computed(() => permissionStore.menus)
const activeMenu = computed(() => route.path)

async function handleLogout() {
  await ElMessageBox.confirm('确定退出登录吗？', '提示', {
    type: 'warning',
    confirmButtonText: '退出',
    cancelButtonText: '取消'
  })
  permissionStore.reset()
  userStore.logout()
  router.push({ name: 'Login' })
}
</script>

<template>
  <el-container class="layout">
    <el-aside class="layout-aside" width="220px">
      <div class="logo">
        <el-icon :size="22" color="#3b82f6"><Cpu /></el-icon>
        <span class="logo-text">ERP 系统</span>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          class="layout-menu"
          background-color="transparent"
          text-color="#c9d1d9"
          active-text-color="#60a5fa"
          :unique-opened="true"
          router
        >
          <el-sub-menu v-for="g in menus" :key="g.title" :index="g.title">
            <template #title>
              <el-icon><component :is="g.icon" /></el-icon>
              <span>{{ g.title }}</span>
            </template>
            <el-menu-item v-for="m in g.children" :key="m.path" :index="m.path">
              <el-icon><component :is="m.icon" /></el-icon>
              <span>{{ m.title }}</span>
            </el-menu-item>
          </el-sub-menu>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container>
      <el-header class="layout-header">
        <div class="header-left">
          <span class="page-title">{{ route.meta.title || 'ERP' }}</span>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleLogout">
            <span class="user-info">
              <el-avatar :size="28" class="user-avatar">
                {{ (userStore.userInfo?.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
              <span class="username">{{ userStore.userInfo?.username || '未登录' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout {
  height: 100vh;
  width: 100vw;
}

.layout-aside {
  background-color: var(--bg-surface);
  border-right: 1px solid var(--border-base);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.logo {
  height: 56px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  border-bottom: 1px solid var(--border-base);
  background: linear-gradient(90deg, rgba(59, 130, 246, 0.08), transparent);
  flex-shrink: 0;
}

.logo-text {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  letter-spacing: 0.5px;
}

.menu-scroll {
  flex: 1;
}

.layout-menu {
  border-right: none;
  padding: 8px 0;
}

.layout-menu :deep(.el-sub-menu__title) {
  color: var(--text-regular);
  margin: 2px 8px;
  border-radius: var(--radius-md);
}

.layout-menu :deep(.el-sub-menu__title:hover) {
  background-color: var(--bg-elevated);
}

.layout-menu :deep(.el-menu-item) {
  margin: 2px 8px 2px 28px;
  border-radius: var(--radius-md);
  height: 40px;
  line-height: 40px;
}

.layout-menu :deep(.el-menu-item.is-active) {
  background-color: var(--color-primary-bg);
  color: var(--color-primary-hover);
}

.layout-menu :deep(.el-menu-item:hover) {
  background-color: var(--bg-elevated);
}

.layout-header {
  height: 56px;
  background-color: var(--bg-surface);
  border-bottom: 1px solid var(--border-base);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.page-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--text-primary);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--text-regular);
  outline: none;
}

.user-avatar {
  background-color: var(--color-primary);
  color: #fff;
  font-size: 13px;
}

.username {
  font-size: 13px;
  color: var(--text-regular);
}

.layout-main {
  background-color: var(--bg-base);
  padding: 20px;
  overflow-y: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
