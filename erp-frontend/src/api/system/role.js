import request from '@/utils/request'

const BASE = '/system/roles'

export function pageRoles(params) {
  return request.get(BASE, { params })
}

export function allRoles() {
  return request.get(`${BASE}/all`)
}

export function addRole(data) {
  return request.post(BASE, data)
}

export function deleteRole(id) {
  return request.delete(`${BASE}/${id}`)
}

export function assignPermissions(id, permIds) {
  return request.put(`${BASE}/${id}/permissions`, permIds)
}

export function getRolePermissions(id) {
  return request.get(`${BASE}/${id}/permissions`)
}
