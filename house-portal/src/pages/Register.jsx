import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { authApi } from '../api/auth'
import { toast } from '../api/request'

/** 注册页：会员自助注册（字段与校验对齐后端 RegisterBody） */
export default function Register() {
  const navigate = useNavigate()
  const [form, setForm] = useState({ username: '', password: '', confirmPassword: '', nickname: '', mobile: '', email: '' })
  const [busy, setBusy] = useState(false)

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const submit = (e) => {
    e.preventDefault()
    const f = form
    if (f.username.length < 3 || f.username.length > 20) { toast('用户名长度 3-20 字符'); return }
    if (f.password.length < 5 || f.password.length > 20) { toast('密码长度 5-20 字符'); return }
    if (f.password !== f.confirmPassword) { toast('两次输入的密码不一致'); return }
    if (f.mobile && !/^1[3-9]\d{9}$/.test(f.mobile)) { toast('手机号格式不正确'); return }
    setBusy(true)
    authApi.register({ ...f, nickname: f.nickname || undefined, mobile: f.mobile || undefined, email: f.email || undefined })
      .then(() => { toast('注册成功，请登录', 'ok'); navigate('/login') })
      .catch(() => {})
      .finally(() => setBusy(false))
  }

  return (
    <div className="flex min-h-screen">
      <div className="hidden w-[45%] flex-col justify-center bg-gradient-to-b from-navy to-navy-deep p-16 md:flex">
        <Link to="/" className="flex items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-steel-light">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none"><path d="M12 3l9 7.5V21h-6v-6H9v6H3V10.5L12 3z" fill="white" /></svg>
          </span>
          <span className="text-2xl font-bold text-white">安家</span>
        </Link>
        <h1 className="mt-10 text-3xl font-bold text-white">开启你的安家之旅</h1>
        <p className="mt-3 text-sm text-[#A9BDD3]">注册成为会员，免费浏览房源、下单与预约</p>
      </div>
      <div className="flex flex-1 items-center justify-center bg-white p-6">
        <form className="w-full max-w-sm" onSubmit={submit}>
          <h1 className="text-2xl font-bold text-ink-1">创建账号</h1>
          <p className="mt-2 text-sm text-ink-2">注册即成为平台会员</p>

          <div className="mt-6 flex flex-col gap-3">
            <input className="input-box" placeholder="用户名（3-20 字符）" value={form.username} onChange={set('username')} autoComplete="username" />
            <input className="input-box" type="password" placeholder="密码（5-20 字符）" value={form.password} onChange={set('password')} autoComplete="new-password" />
            <input className="input-box" type="password" placeholder="确认密码" value={form.confirmPassword} onChange={set('confirmPassword')} autoComplete="new-password" />
            <div className="grid grid-cols-2 gap-3">
              <input className="input-box" placeholder="昵称（选填）" value={form.nickname} onChange={set('nickname')} />
              <input className="input-box" placeholder="手机号" value={form.mobile} onChange={set('mobile')} />
            </div>
            <input className="input-box" placeholder="邮箱（选填）" value={form.email} onChange={set('email')} />
          </div>

          <div className="mt-4 flex items-center gap-2 text-xs text-ink-2">
            <span className="h-4 w-4 rounded border border-line bg-white" />
            我已阅读并同意《用户协议》与《隐私政策》
          </div>

          <button type="submit" disabled={busy} className="btn-primary mt-4 h-11 w-full text-[15px]">
            {busy ? '注册中…' : '注 册'}
          </button>
          <div className="mt-4 text-center text-sm text-ink-2">
            已有账号？<Link to="/login" className="font-medium text-steel hover:underline">去登录</Link>
          </div>
        </form>
      </div>
    </div>
  )
}