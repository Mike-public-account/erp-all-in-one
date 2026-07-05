import request from '@/utils/request'

const BASE = '/base/customers'

export function pageCustomers(params) {
  return request.get(`${BASE}/page`, { params })
}

export function getCustomer(id) {
  return request.get(`${BASE}/${id}`)
}

export function addCustomer(data) {
  return request.post(BASE, data)
}

export function updateCustomer(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

export function deleteCustomer(id) {
  return request.delete(`${BASE}/${id}`)
}
