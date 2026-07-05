import request from '@/utils/request'

const BASE = '/system/users'

export function pageUsers(params) {
  return request.get(BASE, { params })
}

export function getUser(id) {
  return request.get(`${BASE}/${id}`)
}

export function addUser(data) {
  return request.post(BASE, data)
}

export function updateUser(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

export function deleteUser(id) {
  return request.delete(`${BASE}/${id}`)
}

export function assignRoles(id, roleIdList) {
  return request.post(`${BASE}/${id}/assign-roles`, roleIdList)
}

export function resetPassword(id) {
  return request.post(`${BASE}/${id}/reset-password`)
}
