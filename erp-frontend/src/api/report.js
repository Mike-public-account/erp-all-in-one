import request from '@/utils/request'

const BASE = '/report'

export function dashboard() {
  return request.get(`${BASE}/dashboard`)
}

export function purchaseSummary(params) {
  return request.get(`${BASE}/purchase-summary`, { params })
}

export function salesSummary(params) {
  return request.get(`${BASE}/sales-summary`, { params })
}

export function inventoryTurnover(params) {
  return request.get(`${BASE}/inventory-turnover`, { params })
}

export function costTrend(params) {
  return request.get(`${BASE}/cost-trend`, { params })
}

export function operateLog(params) {
  return request.get(`${BASE}/operate-log`, { params })
}
