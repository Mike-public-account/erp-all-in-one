import request from '@/utils/request'
import { downloadFile } from '@/utils/download'

const BOM = '/production/bom'
const WO = '/production/work-orders'
const SO = '/sales/orders'

// ===== BOM =====
export function pageBom(params) {
  return request.get(BOM, { params })
}

export function addBom(data) {
  return request.post(BOM, data)
}

export function updateBom(id, data) {
  return request.put(`${BOM}/${id}`, data)
}

export function deleteBom(id) {
  return request.delete(`${BOM}/${id}`)
}

export function listBomByProduct(productId) {
  return request.get(`${BOM}/product/${productId}`)
}

export function calcCost(productId) {
  return request.get(`${BOM}/${productId}/calc-cost`)
}

/**
 * 获取成品物料列表及BOM配置状态（供BOM管理主页面使用）
 */
export function listProductsWithBomStatus() {
  return request.get(`${BOM}/products`)
}

// ===== 工单 =====
export function pageWorkOrders(params) {
  return request.get(WO, { params })
}

export function getWorkOrder(id) {
  return request.get(`${WO}/${id}`)
}

export function createWorkOrder(data) {
  return request.post(WO, data)
}

export function pickMaterial(id, data) {
  return request.put(`${WO}/${id}/pick-material`, data)
}

export function finishWorkOrder(id, data) {
  return request.put(`${WO}/${id}/finish`, data)
}

export function cancelWorkOrder(id) {
  return request.put(`${WO}/cancel/${id}`)
}

export function batchCancelWorkOrders(ids) {
  return request.put(`${WO}/batch/cancel`, ids)
}

export function exportWorkOrders(params) {
  return downloadFile(`${WO}/export`, params, '生产工单台账.xlsx')
}

// ===== 销售订单（供生产模块使用） =====
export function pagePendingWorkOrders(params) {
  return request.get(`${SO}/pending-work-order`, { params })
}
