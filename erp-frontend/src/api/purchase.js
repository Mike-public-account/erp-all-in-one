import request from '@/utils/request'
import { downloadFile, uploadFile } from '@/utils/download'

const ORDER_BASE = '/purchase/orders'
const RECON_BASE = '/purchase/reconciliation'

// ===== 采购订单 =====
export function pageOrders(params) {
  return request.get(ORDER_BASE, { params })
}

export function getOrder(id) {
  return request.get(`${ORDER_BASE}/${id}`)
}

export function createOrder(data) {
  return request.post(ORDER_BASE, data)
}

export function submitOrder(id) {
  return request.put(`${ORDER_BASE}/${id}/submit`)
}

export function receiptOrder(id) {
  return request.put(`${ORDER_BASE}/${id}/receipt`)
}

export function cancelOrder(id) {
  return request.put(`${ORDER_BASE}/${id}/cancel`)
}

export function timeoutPreview(params) {
  return request.get(`${ORDER_BASE}/timeout-preview`, { params })
}

export function auditOrder(id, data) {
  return request.put(`${ORDER_BASE}/${id}/audit`, { ...data, orderId: id })
}

export function listAuditLogs(id) {
  return request.get(`${ORDER_BASE}/${id}/audit/list`)
}

export function importOrders(file) {
  return uploadFile(`${ORDER_BASE}/import`, file)
}

// ===== 预付款 =====
export function prepay(data) {
  return request.post(`${ORDER_BASE}/prepay`, data)
}

export function writeOffPrepay(id, amount, itemId) {
  return request.put(`${ORDER_BASE}/prepay/${id}/writeOff`, null, {
    params: { amount, itemId }
  })
}

export function pagePrepay(params) {
  return request.get(`${ORDER_BASE}/prepay/page`, { params })
}

// ===== 对账 =====
export function pageReconciliation(params) {
  return request.get(`${RECON_BASE}/page`, { params })
}

export function createReconciliation(data) {
  return request.post(RECON_BASE, data)
}

export function confirmReconciliation(id) {
  return request.put(`${RECON_BASE}/${id}/confirm`)
}

export function getReconciliation(id) {
  return request.get(`${RECON_BASE}/${id}`)
}

export function getSupplierMaterial(supplierId) {
  return request.get(`${ORDER_BASE}/supplier/${supplierId}/material`)
}

export function calcPurchaseTotal(data) {
  return request.post(`${ORDER_BASE}/calc`, data)
}
