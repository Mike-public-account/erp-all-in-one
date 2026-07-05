import { usePermissionStore } from '@/stores/permission'

// v-permission="'system:user:add'" 或 v-permission="['a','b']"（任一满足即显示）
function check(el, binding) {
  const permissionStore = usePermissionStore()
  const value = binding.value
  const codes = Array.isArray(value) ? value : [value]
  const ok = codes.some((c) => permissionStore.hasPerm(c))
  if (!ok) {
    el.parentNode && el.parentNode.removeChild(el)
  }
}

export const permissionDirective = {
  mounted: check
}
