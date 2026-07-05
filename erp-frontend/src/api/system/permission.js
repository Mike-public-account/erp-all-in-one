import request from '@/utils/request'

// 全量权限树（仅 system:perm:list 持有者可用）
export function getPermissionTree() {
  return request.get('/system/permissions/tree')
}
