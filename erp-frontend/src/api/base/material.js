import request from '@/utils/request'
import { downloadFile, uploadFile } from '@/utils/download'

const BASE = '/base/materials'

export function pageMaterials(params) {
  return request.get(`${BASE}/page`, { params })
}

export function getMaterial(id) {
  return request.get(`${BASE}/${id}`)
}

export function addMaterial(data) {
  return request.post(BASE, data)
}

export function updateMaterial(id, data) {
  return request.put(`${BASE}/${id}`, data)
}

export function deleteMaterial(id) {
  return request.delete(`${BASE}/${id}`)
}

export function getStockSummary(id) {
  return request.get(`${BASE}/${id}/stock-summary`)
}

export function getAllStockSummary(params) {
  return request.get(`${BASE}/stock/all`, { params })
}

export function batchSave(data) {
  return request.post(`${BASE}/batch`, data)
}

export function importMaterials(file) {
  return uploadFile(`${BASE}/import`, file)
}

export function exportMaterials(params) {
  return downloadFile(`${BASE}/export`, params, '物料档案.xlsx')
}
