import { useState } from 'react'
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { toast } from '../api/request'

function BrandPanel() {
  return (
    <div className="hidden w-[45%] flex-col justify-center bg-gradient-to-b from-navy to-navy-deep p-16 md:flex">
      <Link to="/" className="flex items-center gap-2.5">
        <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-steel-light">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none"><path d="M12 3l9 7.5V21h-6v-6H9v6H3V10.5L12 3z" fill="white" /></svg>
        </span>
        <span className="text-2xl font-bold text-white">安家</span>
      </Link>
      <h1 className="mt-10 text-3xl font-bold text-white">找到属于你的理想家</h1>
      <p className="mt-3 text-sm text-[#A9BDD3]">真实房源 · 在线下单 · 全流程透明可查</p>
      <div className="mt-10 flex flex-col gap-4">
        {[['1', '找好房'], ['2', '在线下单'], ['3', '交易完成']].map(([n, t]) => (
          <div key={n} className="flex items-center gap-3">
            <span className="flex h-7 w-7 items-center justify-center rounded-full bg-white/10 text-xs font-semibold text-white">{n}</span>
            <span className="text-sm text-[#C6D4E2]">{t}</span>
          </div>
        ))}
      </div>
    </div>
  )
}

/** 登录页：分屏布局；成功后回跳 redirect 参数或首页 */
export default function Login() {
  const { isLogin, login } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const redirect = params.get('redirect') || '/'
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)

  if (isLogin) return <Navigate to={redirect} replace />

  const submit = (e) => {
    e.preventDefault()
    if (!username.trim() || !password) { toast('请输入用户名和密码'); return }
    setBusy(true)
    login({ username: username.trim(), password })
      .then(() => navigate(redirect, { replace: true }))
      .catch(() => {})
      .finally(() => setBusy(false))
  }

  return (
    <div className="flex min-h-screen">
      <BrandPanel />
      <div className="flex flex-1 items-center justify-center bg-white p-6">
        <form className="w-full max-w-sm" onSubmit={submit}>
          <div className="mb-6 md:hidden">
            <Link to="/" className="flex items-center gap-2">
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-navy">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none"><path d="M12 3l9 7.5V21h-6v-6H9v6H3V10.5L12 3z" fill="white" /></svg>
              </span>
              <span className="text-xl font-bold text-ink-1">安家</span>
            </Link>
          </div>
          <h1 className="text-2xl font-bold text-ink-1">欢迎回来</h1>
          <p className="mt-2 text-sm text-ink-2">登录后即可下单、预约与收藏房源</p>

          <div className="mt-6 flex flex-col gap-4">
            <input className="input-box" placeholder="用户名" value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" />
            <input className="input-box" type="password" placeholder="密码" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" />
          </div>

          <button type="submit" disabled={busy} className="btn-primary mt-5 h-11 w-full text-[15px]">
            {busy ? '登录中…' : '登 录'}
          </button>

          <div className="mt-4 text-center text-sm text-ink-2">
            还没有账号？<Link to="/register" className="font-medium text-steel hover:underline">立即注册</Link>
          </div>
          <p className="mt-6 text-center text-xs text-ink-3">登录代表同意《用户协议》与《隐私政策》</p>
        </form>
      </div>
    </div>
  )
}