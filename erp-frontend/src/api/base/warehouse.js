import request from '@/utils/request'

const BASE = '/base/warehouses'

export function pageWarehouses(params) {
  return request.get(`${BASE}/page`, { params })
}

export function getWarehouse(id) {
  return request.get(`${BASE}/${id}`)
}

export function addWarehouse(data) {
  return request.post(BASE, data)
}

export function updateWarehouse(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

export function deleteWarehouse(id) {
  return request.delete(`${BASE}/${id}`)
}
