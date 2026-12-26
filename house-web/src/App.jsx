import { BrowserRouter, Routes, Route } from 'react-router-dom'
import { ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { AuthProvider } from './context/AuthContext'
import { ChatProvider } from './context/ChatContext'
import BasicLayout from './layouts/BasicLayout'
import Login from './pages/login'
import Dashboard from './pages/dashboard'
import Profile from './pages/profile'
import NotFound from './pages/NotFound'
import HomeRedirect from './pages/HomeRedirect'
// 系统管理
import UserPage from './pages/system/user'
import RolePage from './pages/system/role'
import MenuPage from './pages/system/menu'
import OperlogPage from './pages/system/operlog'
// 小区管理
import CommunityPage from './pages/community'
import BuildingPage from './pages/community/building'
// 房源管理
import LeasePage from './pages/listing/lease'
import SellPage from './pages/listing/sell'
// 订单管理
import LeaseOrderPage from './pages/order/lease'
import SellOrderPage from './pages/order/sell'
import PayPage from './pages/order/pay'
import AppointmentPage from './pages/order/appointment'
// 工具
import MortgagePage from './pages/tool/mortgage'
// 在线聊天与监管
import ChatPage from './pages/chat'
import ChatMonitorPage from './pages/chat/monitor'

/**
 * 应用入口路由。
 * 侧边栏由后端 /getRouters 驱动（路径 = 目录path/菜单path），此处静态注册全部页面，
 * 与后端菜单 component 字符串（如 system/user/index）一一对应。
 */
export default function App() {
  return (
    <ConfigProvider locale={zhCN} theme={{ token: { colorPrimary: '#1677ff' } }}>
      <AuthProvider>
        <BrowserRouter>
          <ChatProvider>
            <Routes>
              <Route path="/login" element={<Login />} />
              <Route path="/" element={<BasicLayout />}>
                <Route index element={<HomeRedirect />} />
                {/* 数据统计 */}
                <Route path="stat/dashboard" element={<Dashboard />} />
                {/* 个人中心 */}
                <Route path="profile" element={<Profile />} />
                {/* 系统管理 */}
                <Route path="system/user" element={<UserPage />} />
                <Route path="system/role" element={<RolePage />} />
                <Route path="system/menu" element={<MenuPage />} />
                <Route path="system/operlog" element={<OperlogPage />} />
                {/* 小区管理 */}
                <Route path="community/community" element={<CommunityPage />} />
                <Route path="community/building" element={<BuildingPage />} />
                {/* 房源管理 */}
                <Route path="listing/lease" element={<LeasePage />} />
                <Route path="listing/sell" element={<SellPage />} />
                {/* 订单管理 */}
                <Route path="order/leaseOrder" element={<LeaseOrderPage />} />
                <Route path="order/sellOrder" element={<SellOrderPage />} />
                <Route path="order/pay" element={<PayPage />} />
                <Route path="order/appointment" element={<AppointmentPage />} />
                {/* 工具 */}
                <Route path="tool/mortgage" element={<MortgagePage />} />
                {/* 在线聊天与监管 */}
                <Route path="chat" element={<ChatPage />} />
                <Route path="chat/monitor" element={<ChatMonitorPage />} />
              </Route>
              <Route path="*" element={<NotFound />} />
            </Routes>
          </ChatProvider>
        </BrowserRouter>
      </AuthProvider>
    </ConfigProvider>
  )
}