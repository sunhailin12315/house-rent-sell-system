import { createContext, useContext, useCallback, useEffect, useState } from 'react'
import { authApi } from '../api/auth'
import { TOKEN_KEY } from '../utils/constants'

const AuthContext = createContext(null)

/**
 * 门户认证上下文：token（portal-token）+ 当前用户（/getInfo）。
 * 门户不需要权限矩阵（会员动作由后端权限控制），只维护登录态与用户信息。
 */
export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY))
  const [user, setUser] = useState(null)
  const [loaded, setLoaded] = useState(false)

  const refresh = useCallback(async () => {
    const t = localStorage.getItem(TOKEN_KEY)
    if (!t) {
      setUser(null)
      setLoaded(true)
      return
    }
    try {
      const res = await authApi.getInfo()
      setUser(res.data?.user || null)
    } catch (e) {
      setUser(null)
    } finally {
      setLoaded(true)
    }
  }, [])

  useEffect(() => {
    refresh()
  }, [refresh, token])

  const login = useCallback(async (payload) => {
    const res = await authApi.login(payload)
    localStorage.setItem(TOKEN_KEY, res.data)
    setToken(res.data)
    const info = await authApi.getInfo()
    const u = info.data?.user || null
    setUser(u)
    setLoaded(true)
    return u
  }, [])

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } catch (e) {
      // 登出接口失败也清本地，保证可退出
    }
    localStorage.removeItem(TOKEN_KEY)
    setToken(null)
    setUser(null)
    setLoaded(true)
  }, [])

  return (
    <AuthContext.Provider value={{ token, user, loaded, isLogin: !!token && !!user, login, logout, refresh }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}