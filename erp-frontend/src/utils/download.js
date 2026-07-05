import request from './request'

// 通用文件下载：调 GET 接口取 blob 并触发浏览器下载
export async function downloadFile(url, params = {}, filename = 'export.xlsx') {
  const response = await request.get(url, {
    params,
    responseType: 'blob'
  })
  const blob = response.data
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(link.href)
}

// 上传文件（POST multipart）
export function uploadFile(url, file, extra = {}) {
  const form = new FormData()
  form.append('file', file)
  Object.entries(extra).forEach(([k, v]) => form.append(k, v))
  return request.post(url, form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
