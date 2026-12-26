import { useCallback } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { toast } from '../api/request'

/**
 * 登录门：包裹需登录动作（收藏/预约/下单/支付/聊天）。
 * 未登录 → 提示并跳登录页带 redirect 参数（登录后回跳）；已登录 → 执行动作。
 * 返回是否执行了动作。
 */
export function useLoginGate() {
  const { isLogin } = useAuth()
  const navigate = useNavigate()
  return useCallback((action) => {
    if (!isLogin) {
      toast('请先登录', 'ok')
      const back = encodeURIComponent(window.location.pathname + window.location.search)
      navigate(`/login?redirect=${back}`)
      return false
    }
    action()
    return true
  }, [isLogin, navigate])
}