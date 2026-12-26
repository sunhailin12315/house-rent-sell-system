import { createContext, useContext, useCallback, useEffect, useState } from 'react'
import { authApi } from '../api'

/**
 * 全局认证上下文：用户信息、角色、权限、路由（侧边栏数据源）。
 * 启动时若有 token 则拉取 getInfo + getRouters；hasPerm 支持 *:*:* 超管通配。
 */
const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [roles, setRoles] = useState([])
  const [permissions, setPermissions] = useState([])
  const [routers, setRouters] = useState([])
  const [loaded, setLoaded] = useState(false)

  const load = useCallback(async () => {
    const token = localStorage.getItem('house-token')
    if (!token) {
      setUser(null)
      setRoles([])
      setPermissions([])
      setRouters([])
      setLoaded(true)
      return
    }
    try {
      const [info, routerRes] = await Promise.all([authApi.getInfo(), authApi.getRouters()])
      setUser(info.data.user || null)
      setRoles(info.data.roles || [])
      setPermissions(info.data.permissions || [])
      setRouters(routerRes.data || [])
    } catch (e) {
      // 401 等由 request 拦截器统一处理；此处清空状态
      setUser(null)
      setRoles([])
      setPermissions([])
      setRouters([])
    } finally {
      setLoaded(true)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const hasPerm = useCallback(
    (perm) => {
      if (!perm) return true
      return permissions.includes('*:*:*') || permissions.includes(perm)
    },
    [permissions]
  )

  const clear = useCallback(() => {
    localStorage.removeItem('house-token')
    setUser(null)
    setRoles([])
    setPermissions([])
    setRouters([])
  }, [])

  const value = { user, roles, permissions, routers, loaded, hasPerm, load, clear }
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)