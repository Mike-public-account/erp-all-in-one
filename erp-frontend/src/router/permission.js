import request from '@/utils/request'
import router from '@/router'
import { usePermissionStore } from '@/stores/permission'
import { useUserStore } from '@/stores/user'
import { flatMenus } from '@/router/menuConfig'

// 收集所有已存在的 view 文件，未实现的回落到 Placeholder
const viewModules = import.meta.glob('/src/views/**/*.vue')
const placeholder = () => import('@/views/Placeholder.vue')

export function resolveComponent(path) {
  const loader = viewModules[path]
  return loader || placeholder
}

// 探测单个菜单权限：调其 list 接口，200→有权限
async function probeOne(menu) {
  try {
    await request.get(menu.probe, {
      params: { pageNum: 1, pageSize: 1 },
      skipErrorHandler: true
    })
    return { permCode: menu.permCode, ok: true }
  } catch (e) {
    const status = e.response?.status
    if (status === 401) {
      throw e
    }
    return { permCode: menu.permCode, ok: false }
  }
}

// 管理员分支：尝试取全量权限树
async function tryAdminTree() {
  try {
    const tree = await request.get('/system/permissions/tree', {
      skipErrorHandler: true
    })
    console.log('Permission tree response:', tree)
    if (Array.isArray(tree) && tree.length > 0) return tree
  } catch (e) {
    const status = e.response?.status
    if (status === 401) {
      throw e
    }
  }
  return null
}

// 注册动态路由（Layout 子路由）
function registerRoutes(menus) {
  // 先清理旧动态路由（重登场景）
  menus.forEach((m) => {
    const name = m.permCode.replace(/[:.]/g, '_')
    if (router.hasRoute(name)) router.removeRoute(name)
  })
  menus.forEach((m) => {
    const name = m.permCode.replace(/[:.]/g, '_')
    const loader = resolveComponent(m.component)
    console.log(`Registering route: ${name} -> ${m.path} -> ${loader === placeholder ? 'Placeholder' : 'Real Component'}`)
    router.addRoute('Layout', {
      path: m.path,
      name,
      component: loader,
      meta: { title: m.title, icon: m.icon, permCode: m.permCode, requiresAuth: true }
    })
  })
  console.log('Registered routes count:', menus.length)
}

// 主入口：登录后调用，加载权限并注册路由
export async function initPermission() {
  const permissionStore = usePermissionStore()
  permissionStore.loaded = false

  const tree = await tryAdminTree()
  if (tree) {
    permissionStore.setAdmin(true)
    permissionStore.setPerms(flatMenus.map((m) => m.permCode))
    registerRoutes(flatMenus)
    permissionStore.loaded = true
    return
  }

  permissionStore.setAdmin(false)
  const results = await Promise.all(flatMenus.map(probeOne))
  const granted = results.filter((r) => r.ok).map((r) => r.permCode)
  permissionStore.setPerms(granted)
  registerRoutes(permissionStore.accessibleRoutes)
  permissionStore.loaded = true
}

// 全局守卫：处理动态路由就绪时机
router.beforeEach(async (to, from) => {
  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  if (to.meta.title) {
    document.title = `${to.meta.title} - ERP 进销存管理系统`
  }

  if (to.name === 'Login') return true

  if (!userStore.token) {
    return { name: 'Login', query: { redirect: to.fullPath } }
  }

  if (!permissionStore.loaded) {
    await initPermission()
    return { path: to.fullPath, replace: true }
  }

  if (to.matched.length === 0) {
    const resolved = router.resolve(to.fullPath)
    if (resolved.matched.length > 0) {
      return { path: to.fullPath, replace: true }
    }
    return { name: 'NotFound' }
  }
  return true
})
