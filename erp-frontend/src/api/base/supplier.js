import request from '@/utils/request'

const BASE = '/base/suppliers'

export function pageSuppliers(params) {
  return request.get(`${BASE}/page`, { params })
}

export function getSupplier(id) {
  return request.get(`${BASE}/${id}`)
}

export function addSupplier(data) {
  return request.post(BASE, data)
}

export function updateSupplier(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

export function deleteSupplier(id) {
  return request.delete(`${BASE}/${id}`)
}

export function getSupplierMaterials(supplierId) {
  return request.get(`${BASE}/${supplierId}/materials`)
}

export function bindSupplierMaterials(supplierId, data) {
  return request.put(`${BASE}/${supplierId}/materials`, data)
}
