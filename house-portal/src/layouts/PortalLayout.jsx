import { Link, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useChat } from '../context/ChatContext'

const NAV_ITEMS = [
  { label: '租房', to: '/houses?category=lease', match: (loc) => loc.pathname === '/houses' && loc.search.includes('lease') },
  { label: '二手房', to: '/houses?category=sell', match: (loc) => loc.pathname === '/houses' && loc.search.includes('sell') },
  { label: '小区', to: '/communities', match: (loc) => loc.pathname.startsWith('/communities') },
  { label: '房贷计算器', to: '/mortgage', match: (loc) => loc.pathname === '/mortgage' },
  { label: '在线咨询', to: '/chat', match: (loc) => loc.pathname.startsWith('/chat'), badge: true }
]

function Logo({ light = false }) {
  return (
    <Link to="/" className="flex items-center gap-2.5">
      <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-navy">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M12 3l9 7.5V21h-6v-6H9v6H3V10.5L12 3z" fill={light ? '#6FA3CC' : 'white'} />
        </svg>
      </span>
      <span className={`text-xl font-bold ${light ? 'text-white' : 'text-ink-1'}`}>安家</span>
    </Link>
  )
}

/** 门户全局布局：Header（吸顶）+ 内容 + Footer */
export default function PortalLayout() {
  const loc = useLocation()
  const { isLogin, user, logout } = useAuth()
  const { conversationUnread } = useChat()

  return (
    <div className="flex min-h-screen flex-col">
      <header className="sticky top-0 z-40 border-b border-line bg-white">
        <div className="mx-auto flex h-[72px] w-full max-w-[1200px] items-center justify-between px-4">
          <Logo />
          <nav className="hidden items-center gap-7 md:flex">
            {NAV_ITEMS.map((item) => (
              <Link key={item.label} to={item.to}
                className={`relative text-[15px] transition-colors ${item.match(loc) ? 'font-semibold text-navy' : 'font-medium text-ink-2 hover:text-navy'}`}>
                {item.label}
                {item.badge && conversationUnread > 0 && (
                  <span className="absolute -right-3 -top-1.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-price px-1 text-[10px] text-white">
                    {conversationUnread}
                  </span>
                )}
              </Link>
            ))}
          </nav>
          <div className="flex items-center gap-3">
            {isLogin ? (
              <>
                <span className="hidden text-sm text-ink-2 sm:inline">{user?.nickName || user?.userName}</span>
                <Link to="/user/orders" className="btn-ghost h-9 px-3 text-sm">个人中心</Link>
                <button type="button" onClick={logout} className="btn-ghost h-9 px-3 text-sm text-ink-3">退出</button>
              </>
            ) : (
              <>
                <Link to="/login" className="px-2 text-[15px] font-medium text-ink-2 hover:text-navy">登录</Link>
                <Link to="/register" className="btn-primary h-9 px-4 text-sm">注册</Link>
              </>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="bg-navy-deep">
        <div className="mx-auto w-full max-w-[1200px] px-4 py-12">
          <div className="flex flex-col justify-between gap-10 md:flex-row">
            <div className="max-w-sm">
              <Logo light />
              <p className="mt-3 text-[13px] leading-6 text-[#8FA0B3]">
                二手房租售全流程数字化服务平台，覆盖房源浏览、在线下单、模拟支付与交易跟踪。
              </p>
            </div>
            <div className="flex gap-16">
              <div>
                <div className="text-[13px] font-semibold text-[#E2E8F0]">房源服务</div>
                <ul className="mt-3 space-y-2.5 text-xs text-[#8FA0B3]">
                  <li><Link to="/houses?category=lease" className="hover:text-white">租房找房</Link></li>
                  <li><Link to="/houses?category=sell" className="hover:text-white">二手房买卖</Link></li>
                  <li><Link to="/communities" className="hover:text-white">小区大全</Link></li>
                </ul>
              </div>
              <div>
                <div className="text-[13px] font-semibold text-[#E2E8F0]">帮助中心</div>
                <ul className="mt-3 space-y-2.5 text-xs text-[#8FA0B3]">
                  <li>下单指南</li>
                  <li>模拟支付说明</li>
                  <li>预约看房</li>
                  <li>在线咨询</li>
                </ul>
              </div>
              <div>
                <div className="text-[13px] font-semibold text-[#E2E8F0]">关于项目</div>
                <ul className="mt-3 space-y-2.5 text-xs text-[#8FA0B3]">
                  <li>项目介绍</li>
                  <li>技术架构</li>
                  <li>开源协议 MIT</li>
                </ul>
              </div>
            </div>
          </div>
          <div className="mt-10 border-t border-white/10 pt-6 text-center text-xs text-[#7A6B58]">
            2026 安家 · Spring Boot 3 + React 全栈毕业设计 · 仅供学习演示使用
          </div>
        </div>
      </footer>
    </div>
  )
}