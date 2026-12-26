import axios from 'axios'

/**
 * axios 封装（对齐 house-web 约定，C 端差异点）：
 * - baseURL=/api（vite 代理到后端 8080）
 * - token 存 localStorage['portal-token']（与管理后台 house-token 隔离，双前端互不干扰）
 * - 响应统一拆 Result：code===200 返回整个 Result（调用方取 .data）；401 清 token 带 redirect 跳登录
 * - C 端无 antd，错误提示用轻量 toast
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 20000
})

let redirecting = false

/** 轻量 toast：顶部滑入，2.5s 自动消失（类名在本文件源码中，Tailwind JIT 可收集） */
export function toast(msg, type = 'error') {
  const el = document.createElement('div')
  el.className = type === 'error'
    ? 'fixed top-4 left-1/2 -translate-x-1/2 z-50 rounded-lg bg-red-600 px-4 py-2 text-sm text-white shadow-lg'
    : 'fixed top-4 left-1/2 -translate-x-1/2 z-50 rounded-lg bg-navy px-4 py-2 text-sm text-white shadow-lg'
  el.textContent = msg
  document.body.appendChild(el)
  setTimeout(() => el.remove(), 2500)
}

function toLogin() {
  if (redirecting) return
  redirecting = true
  localStorage.removeItem('portal-token')
  const back = encodeURIComponent(window.location.pathname + window.location.search)
  toast('登录状态已过期，请重新登录')
  setTimeout(() => {
    window.location.href = `/login?redirect=${back}`
  }, 300)
}

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('portal-token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (resp) => {
    const data = resp.data
    if (data && typeof data.code !== 'undefined' && data.code !== 200) {
      if (data.code === 401) {
        toLogin()
      } else {
        toast(data.msg || '请求失败')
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
      toast('没有访问权限')
    } else {
      toast(err.response?.data?.msg || err.message || '网络错误')
    }
    return Promise.reject(err)
  }
)

export default request