import request from '@/utils/request'
import { downloadFile, uploadFile } from '@/utils/download'

const BASE = '/sales/orders'
const LOG = '/sales/logistics'

// 销售订单
export function pageOrders(params) {
  return request.get(BASE, { params })
}

export function getOrder(id) {
  return request.get(`${BASE}/${id}`)
}

export function createOrder(data) {
  return request.post(BASE, data)
}

export function cancelOrder(id) {
  return request.put(`${BASE}/${id}/cancel`)
}

export function shipOrder(id, warehouseId) {
  return request.put(`${BASE}/${id}/ship`, null, { params: { warehouseId } })
}

export function shipOrderFull(data) {
  return request.post(`${BASE}/ship`, data)
}

export function paymentOrder(id, data) {
  return request.put(`${BASE}/${id}/payment`, data)
}

export function creditWarning(params) {
  return request.get(`${BASE}/credit-warning`, { params })
}

export function exportOrders(params) {
  return downloadFile(`${BASE}/export`, params, '销售订单列表.xlsx')
}

export function getGross(id) {
  return request.get(`${BASE}/${id}/gross`)
}

export function importOrders(file) {
  return uploadFile(`${BASE}/import`, file)
}

// 物流对账
export function listLogistics(orderId) {
  return request.get(`${LOG}/order/${orderId}`)
}

export function listAllLogistics() {
  return request.get(LOG)
}

export function reconcileLogistics(data) {
  return request.post(`${LOG}/reconcile`, data)
}
