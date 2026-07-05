import request from '@/utils/request'

export function pageLogs(params) {
  return request.get('/system/logs', { params })
}
