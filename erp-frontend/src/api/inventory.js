import request from '@/utils/request'

const BASE = '/inventory'

// 库存列表（GET /inventory/list，query 参数）
export function stockList(params) {
  return request.get(`${BASE}/list`, { params })
}

// 库存流水分页查询（GET /inventory/record/page）
export function stockRecordPage(params) {
  return request.get(`${BASE}/record/page`, { params })
}

// 库存流水（GET /inventory/record/{materialId}）
export function stockRecord(materialId) {
  return request.get(`${BASE}/record/${materialId}`)
}

// 库存盘点调整（POST /inventory/adjust）
export function stockAdjust(data) {
  return request.post(`${BASE}/adjust`, data)
}

// 批量盘点调整（POST /inventory/adjust/batch）
export function batchAdjust(data) {
  return request.post(`${BASE}/adjust/batch`, data)
}

// 库存预警（GET /inventory/warning）
export function stockWarning() {
  return request.get(`${BASE}/warning`)
}

// 预占列表（GET /inventory/preoccupy）
export function preoccupyList() {
  return request.get(`${BASE}/preoccupy`)
}

// 新增预占（POST /inventory/preoccupy/add）
export function preOccupy(data) {
  return request.post(`${BASE}/preoccupy/add`, data)
}

// 按单据释放预占（POST /inventory/preoccupy/release/ref?refId=&refType=）
export function releaseByRef(refId, refType) {
  return request.post(`${BASE}/preoccupy/release/ref`, null, {
    params: { refId, refType }
  })
}

// 释放单条预占（POST /inventory/preoccupy/release/single，body=InvPreoccupy）
export function releaseSingle(data) {
  return request.post(`${BASE}/preoccupy/release/single`, data)
}
