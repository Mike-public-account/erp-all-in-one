import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { menuConfig, flatMenus } from '@/router/menuConfig'

export const usePermissionStore = defineStore('permission', () => {
  // 是否管理员（能取到全量权限树）
  const isAdmin = ref(false)
  // 当前用户拥有的菜单级权限码集合
  const permSet = ref(new Set())
  // 加载状态
  const loaded = ref(false)

  // 渲染用菜单树（已按权限过滤）
  const menus = computed(() => {
    if (isAdmin.value) {
      // 管理员：全部菜单
      return menuConfig
    }
    // 普通用户：仅保留有权限的子项；空组隐藏
    return menuConfig
      .map((group) => ({
        ...group,
        children: group.children.filter((m) => permSet.value.has(m.permCode))
      }))
      .filter((g) => g.children.length > 0)
  })

  // 可访问的路由列表（用于动态注册）
  const accessibleRoutes = computed(() => {
    if (isAdmin.value) return flatMenus
    return flatMenus.filter((m) => permSet.value.has(m.permCode))
  })

  function setAdmin(val) {
    isAdmin.value = val
  }

  function setPerms(codes) {
    permSet.value = new Set(codes)
  }

  function addPerm(code) {
    permSet.value.add(code)
  }

  // 按钮级权限判断
  function hasPerm(code) {
    if (isAdmin.value) return true
    if (permSet.value.has(code)) return true
    const prefix = code.replace(/:\w+$/, ':')
    return [...permSet.value].some(p => p.startsWith(prefix))
  }

  function reset() {
    isAdmin.value = false
    permSet.value = new Set()
    loaded.value = false
  }

  return {
    isAdmin,
    permSet,
    loaded,
    menus,
    accessibleRoutes,
    setAdmin,
    setPerms,
    addPerm,
    hasPerm,
    reset
  }
})
