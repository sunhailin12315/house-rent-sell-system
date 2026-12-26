import { Routes, Route, Navigate } from 'react-router-dom'
import PortalLayout from './layouts/PortalLayout'
import UserLayout from './layouts/UserLayout'
import Home from './pages/Home'
import Houses from './pages/Houses'
import HouseDetail from './pages/HouseDetail'
import Communities from './pages/Communities'
import CommunityDetail from './pages/CommunityDetail'
import OrderConfirm from './pages/OrderConfirm'
import Pay from './pages/Pay'
import Chat from './pages/Chat'
import Mortgage from './pages/Mortgage'
import Login from './pages/Login'
import Register from './pages/Register'
import NotFound from './pages/NotFound'
import UserOrders from './pages/user/UserOrders'
import UserAppointments from './pages/user/UserAppointments'
import UserFavorites from './pages/user/UserFavorites'
import UserNotices from './pages/user/UserNotices'
import UserProfile from './pages/user/UserProfile'

/** 门户路由总装（见 docs/portal-design.md §5.1） */
export default function App() {
  return (
    <Routes>
      <Route element={<PortalLayout />}>
        <Route path="/" element={<Home />} />
        <Route path="/houses" element={<Houses />} />
        <Route path="/houses/:category/:id" element={<HouseDetail />} />
        <Route path="/communities" element={<Communities />} />
        <Route path="/communities/:id" element={<CommunityDetail />} />
        <Route path="/order/confirm" element={<OrderConfirm />} />
        <Route path="/pay/:category/:id" element={<Pay />} />
        <Route path="/chat" element={<Chat />} />
        <Route path="/mortgage" element={<Mortgage />} />
        <Route path="/user" element={<UserLayout />}>
          <Route index element={<Navigate to="/user/orders" replace />} />
          <Route path="orders" element={<UserOrders />} />
          <Route path="appointments" element={<UserAppointments />} />
          <Route path="favorites" element={<UserFavorites />} />
          <Route path="notices" element={<UserNotices />} />
          <Route path="profile" element={<UserProfile />} />
        </Route>
      </Route>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="*" element={<NotFound />} />
    </Routes>
  )
}