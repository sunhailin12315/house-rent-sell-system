import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

/**
 * 首页重定向：按权限选择落地页。
 * 管理员/经纪人 → 统计仪表盘；会员 → 租房房源；其余 → 个人中心。
 */
export default function HomeRedirect() {
  const { hasPerm, loaded } = useAuth()
  if (!loaded) return null
  if (hasPerm('stat:dashboard:view')) return <Navigate to="/stat/dashboard" replace />
  if (hasPerm('listing:lease:list')) return <Navigate to="/listing/lease" replace />
  return <Navigate to="/profile" replace />
}