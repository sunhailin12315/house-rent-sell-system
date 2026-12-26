import { Link, Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const MENU = [
  {
    label: '我的订单', to: '/user/orders',
    icon: 'M6 3h12v18l-3-2-3 2-3-2-3 2V3z M9 8h6 M9 12h6'
  },
  {
    label: '我的预约', to: '/user/appointments',
    icon: 'M3 5h18v16H3V5z M3 10h18 M8 3v4 M16 3v4'
  },
  {
    label: '我的收藏', to: '/user/favorites',
    icon: 'M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z'
  },
  {
    label: '消息通知', to: '/user/notices',
    icon: 'M6 9a6 6 0 1 1 12 0c0 5 2 6 2 6H4s2-1 2-6z M10 19a2 2 0 0 0 4 0'
  },
  {
    label: '账号设置', to: '/user/profile',
    icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M4 20c0-4 3.6-6 8-6s8 2 8 6'
  }
]

/** 个人中心布局：登录守卫 + 侧边导航 + 内容区 */
export default function UserLayout() {
  const { loaded, isLogin, user } = useAuth()

  if (!loaded) return null
  if (!isLogin) {
    return <Navigate to={`/login?redirect=${encodeURIComponent('/user/orders')}`} replace />
  }

  return (
    <div className="mx-auto flex w-full max-w-[1200px] flex-col gap-6 px-4 py-8 md:flex-row">
      <aside className="card w-full self-start p-3 md:w-[220px] md:sticky md:top-24">
        <div className="flex items-center gap-2.5 rounded-lg p-2">
          <span className="flex h-10 w-10 items-center justify-center rounded-full bg-tint">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <circle cx="12" cy="8" r="4" fill="#3E6C9E" />
              <path d="M4 20c0-4 3.6-6 8-6s8 2 8 6" fill="#3E6C9E" />
            </svg>
          </span>
          <div>
            <div className="text-sm font-semibold text-ink-1">{user?.nickName || user?.userName}</div>
            <span className="pill mt-0.5">会员</span>
          </div>
        </div>
        <div className="my-2 h-px bg-input" />
        <nav className="flex flex-col gap-1">
          {MENU.map((m) => (
            <Link key={m.to} to={m.to}
              className={({ isActive }) =>
                `flex h-10 items-center gap-2 rounded-lg px-3 text-sm transition-colors ${isActive ? 'bg-tint font-semibold text-navy' : 'text-ink-2 hover:bg-input'}`
              }>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d={m.icon} stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
              </svg>
              {m.label}
            </Link>
          ))}
        </nav>
      </aside>
      <section className="min-w-0 flex-1">
        <Outlet />
      </section>
    </div>
  )
}