import { Button } from 'antd'
import { useAuth } from '../context/AuthContext'

/**
 * 权限按钮：无对应权限时不渲染（后端仍有 @PreAuthorize 兜底）。
 */
export default function PermButton({ perm, children, ...rest }) {
  const { hasPerm } = useAuth()
  if (!hasPerm(perm)) return null
  return (
    <Button {...rest}>{children}</Button>
  )
}