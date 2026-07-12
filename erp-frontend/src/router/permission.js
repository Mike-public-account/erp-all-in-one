import request from '@/utils/request'
import router from '@/router'
import { usePermissionStore } from '@/stores/permission'
import { useUserStore } from '@/stores/user'
import { flatMenus, menuConfig } from '@/router/menuConfig'

// 收集所有已存在的 view 文件，未实现的回落到 Placeholder
const viewModules = import.meta.glob('/src/views/**/*.vue')
const placeholder = () => import('@/views/Placeholder.vue')

export function resolveComponent(path) {
  // 先尝试直接匹配
  let loader = viewModules[path]
  
  // Windows 路径兼容：如果直接匹配失败，尝试转换路径分隔符
  if (!loader) {
    const normalizedPath = path.replace(/\\/g, '/')
    loader = viewModules[normalizedPath]
  }
  
  // 如果还是找不到，尝试去掉开头的斜杠
  if (!loader && path.startsWith('/')) {
    loader = viewModules[path.slice(1)]
  }
  
  console.log(`resolveComponent: ${path} -> ${loader ? 'Found' : 'Placeholder'}`)
  return loader || placeholder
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

  try {
    // 调用后端新增接口获取当前用户权限码集合
    // 注意：后端返回的 Set<String> 在 JSON 序列化后变为数组
    const permArray = await request.get('/system/users/my-permissions')
    console.log('User permissions from backend:', permArray)

    if (permArray && permArray.length > 0) {
      // 设置权限码集合（转换为 Set 便于快速查找）
      permissionStore.setPerms(permArray)
      
      // 判断是否为管理员（拥有所有菜单权限）
      const allMenuPerms = flatMenus.map(m => m.permCode)
      const permSet = new Set(permArray)
      
      // 调试：检查哪些菜单权限码缺失
      const missingPerms = allMenuPerms.filter(perm => !permSet.has(perm))
      console.log('All required menu permCodes:', allMenuPerms)
      console.log('Missing permCodes:', missingPerms)
      
      const isAdmin = allMenuPerms.every(perm => permSet.has(perm))
      console.log('Is admin:', isAdmin)
      permissionStore.setAdmin(isAdmin)
      
      // 注册有权限的路由
      registerRoutes(permissionStore.accessibleRoutes)
      console.log('Accessible routes count:', permissionStore.accessibleRoutes.length)
      
      // 调试：打印当前用户拥有的菜单权限码（Pinia ref在store中自动解包，不需要.value）
      const currentPermSet = permissionStore.permSet
      const userMenuPerms = currentPermSet && currentPermSet.size > 0 
        ? Array.from(currentPermSet).filter(p => p.endsWith(':list') || p.endsWith(':view')).sort()
        : []
      console.log('User menu permissions:', userMenuPerms)
      
      // 调试：检查每个菜单组是否有匹配的权限
      menuConfig.forEach(group => {
        const matchedChildren = group.children.filter(m => currentPermSet && currentPermSet.has(m.permCode))
        console.log(`Menu group "${group.title}": matched ${matchedChildren.length}/${group.children.length} items`)
        if (matchedChildren.length > 0) {
          console.log('  Matched:', matchedChildren.map(m => m.permCode))
        }
      })
    } else {
      // 无权限
      permissionStore.setAdmin(false)
      permissionStore.setPerms([])
      registerRoutes([])
    }
  } catch (e) {
    console.error('Failed to load permissions:', e)
    permissionStore.setAdmin(false)
    permissionStore.setPerms([])
    registerRoutes([])
    throw e
  } finally {
    permissionStore.loaded = true
  }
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
    try {
      await initPermission()
      return { path: to.fullPath, replace: true }
    } catch (e) {
      console.error('Failed to init permission, redirecting to login:', e)
      userStore.logout()
      return { name: 'Login', query: { redirect: to.fullPath } }
    }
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
