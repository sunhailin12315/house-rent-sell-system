import { useEffect, useState } from 'react'
import { authApi } from '../../api/auth'
import { useAuth } from '../../context/AuthContext'
import { toast } from '../../api/request'

/** 账号设置：资料修改 + 修改密码（改密成功后端删除令牌 → 本地登出回登录页） */
export default function UserProfile() {
  const { logout } = useAuth()
  const [profile, setProfile] = useState(null)
  const [form, setForm] = useState({ nickname: '', mobile: '', email: '' })
  const [pwd, setPwd] = useState({ oldPassword: '', newPassword: '', confirm: '' })
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    authApi.profile().then((r) => {
      const u = r.data || {}
      setProfile(u)
      setForm({ nickname: u.nickName || '', mobile: u.mobile || '', email: u.email || '' })
    }).catch(() => {})
  }, [])

  const saveProfile = () => {
    if (form.mobile && !/^1[3-9]\d{9}$/.test(form.mobile)) { toast('手机号格式不正确'); return }
    setBusy(true)
    authApi.updateProfile({ nickName: form.nickname, mobile: form.mobile, email: form.email })
      .then(() => toast('资料已保存', 'ok'))
      .catch(() => {})
      .finally(() => setBusy(false))
  }

  const changePwd = () => {
    if (pwd.newPassword.length < 5 || pwd.newPassword.length > 20) { toast('新密码长度 5-20 字符'); return }
    if (pwd.newPassword !== pwd.confirm) { toast('两次输入的新密码不一致'); return }
    setBusy(true)
    authApi.updatePwd({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
      .then(() => {
        toast('密码已修改，请重新登录', 'ok')
        setTimeout(() => logout(), 800)
      })
      .catch(() => {})
      .finally(() => setBusy(false))
  }

  if (!profile) return <div className="py-16 text-center text-sm text-ink-3">加载中…</div>

  return (
    <div className="flex flex-col gap-5">
      <div className="card p-6">
        <div className="text-base font-bold text-ink-1">基本资料</div>
        <div className="mt-4 grid gap-4 sm:grid-cols-2">
          <label className="text-xs text-ink-2">
            昵称
            <input className="input-box mt-1" value={form.nickname} onChange={(e) => setForm({ ...form, nickname: e.target.value })} />
          </label>
          <label className="text-xs text-ink-2">
            手机号
            <input className="input-box mt-1" value={form.mobile} onChange={(e) => setForm({ ...form, mobile: e.target.value })} />
          </label>
          <label className="text-xs text-ink-2 sm:col-span-2">
            邮箱
            <input className="input-box mt-1" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </label>
        </div>
        <div className="mt-3 text-xs text-ink-3">用户名 {profile.userName}（注册后不可改）</div>
        <button type="button" disabled={busy} className="btn-primary mt-4 h-10 px-6 text-sm" onClick={saveProfile}>保存资料</button>
      </div>

      <div className="card p-6">
        <div className="text-base font-bold text-ink-1">修改密码</div>
        <div className="mt-4 grid gap-4 sm:grid-cols-3">
          <label className="text-xs text-ink-2">
            原密码
            <input type="password" className="input-box mt-1" value={pwd.oldPassword} onChange={(e) => setPwd({ ...pwd, oldPassword: e.target.value })} />
          </label>
          <label className="text-xs text-ink-2">
            新密码
            <input type="password" className="input-box mt-1" value={pwd.newPassword} onChange={(e) => setPwd({ ...pwd, newPassword: e.target.value })} />
          </label>
          <label className="text-xs text-ink-2">
            确认新密码
            <input type="password" className="input-box mt-1" value={pwd.confirm} onChange={(e) => setPwd({ ...pwd, confirm: e.target.value })} />
          </label>
        </div>
        <button type="button" disabled={busy} className="btn-outline mt-4 h-10 px-6 text-sm" onClick={changePwd}>修改密码</button>
        <p className="mt-2 text-xs text-ink-3">修改成功后需重新登录（后端会立即失效当前令牌）</p>
      </div>
    </div>
  )
}