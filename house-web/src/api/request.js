import axios from 'axios'
import { message } from 'antd'

/**
 * axios 封装：
 * - baseURL=/api（vite 代理到后端 8080）
 * - 请求自动携带 Bearer token
 * - 响应统一拆 Result：code===200 返回 data；401 清 token 跳登录；其余弹错误提示
 * - blob（导出下载）直接透传
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 20000
})

let redirecting = false

function toLogin() {
  if (redirecting) return
  redirecting = true
  localStorage.removeItem('house-token')
  message.error('登录状态已过期，请重新登录')
  setTimeout(() => {
    window.location.href = '/login'
  }, 300)
}

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('house-token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (resp) => {
    // 文件下载（blob）直接返回原始响应
    if (resp.config.responseType === 'blob') {
      return resp
    }
    const data = resp.data
    if (data && typeof data.code !== 'undefined' && data.code !== 200) {
      if (data.code === 401) {
        toLogin()
      } else {
        message.error(data.msg || '请求失败')
      }
      return Promise.reject(new Error(data.msg || `business error ${data.code}`))
    }
    return data
  },
  (err) => {
    const status = err.response?.status
    if (status === 401) {
      toLogin()
    } else if (status === 403) {
      message.error('没有访问权限')
    } else {
      message.error(err.response?.data?.msg || err.message || '网络错误')
    }
    return Promise.reject(err)
  }
)

/** 通用下载：GET blob → 触发浏览器保存 */
export async function download(url, params, fallbackName) {
  const resp = await request.get(url, { params, responseType: 'blob' })
  let filename = fallbackName
  const disposition = resp.headers['content-disposition']
  if (disposition) {
    const m = disposition.match(/filename\*=utf-8''([^;]+)/i)
    if (m) filename = decodeURIComponent(m[1])
  }
  const blobUrl = URL.createObjectURL(resp.data)
  const a = document.createElement('a')
  a.href = blobUrl
  a.download = filename || 'download.xlsx'
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(blobUrl)
}

/** 通用上传：POST multipart */
export function uploadFile(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/common/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export default request