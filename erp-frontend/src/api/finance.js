import request from '@/utils/request'

const COST = '/finance/cost'
const SUGG = '/finance/suggestion'

// 成本核算
export function realtimeCost(productId) {
  return request.get(`${COST}/realtime`, { params: { productId } })
}

export function listCost(params) {
  return request.get(`${COST}/list`, { params })
}

export function listCostByPeriod(params) {
  return request.get(`${COST}/period`, { params })
}

export function calcNow(period) {
  return request.post(`${COST}/calc-now`, null, { params: { period } })
}

// 采购建议
export function listSuggestion(params) {
  return request.get(`${SUGG}/list`, { params })
}

export function refreshSuggestion() {
  return request.post(`${SUGG}/refresh`)
}
