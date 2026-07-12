import { usePermissionStore } from '@/stores/permission'

// v-permission="'system:user:add'" 或 v-permission="['a','b']"（任一满足即显示）
function check(el, binding) {
  const permissionStore = usePermissionStore()
  const value = binding.value
  const codes = Array.isArray(value) ? value : [value]
  const ok = codes.some((c) => permissionStore.hasPerm(c))
  
  if (ok) {
    // 有权限：恢复显示
    el.style.display = ''
    el.style.visibility = ''
    el.style.opacity = ''
  } else {
    // 无权限：隐藏但不移除，保持响应性
    el.style.display = 'none'
  }
}

export const permissionDirective = {
  mounted: check,
  updated: check
}
