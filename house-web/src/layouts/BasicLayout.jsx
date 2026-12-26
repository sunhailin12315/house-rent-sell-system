import { useEffect, useMemo, useState } from 'react'
import { Layout, Menu, Dropdown, Avatar, Breadcrumb, Spin, Button, Badge, Empty, Divider } from 'antd'
import {
  UserOutlined, LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined,
  SettingOutlined, HomeOutlined, BankOutlined, UnorderedListOutlined, BarChartOutlined,
  ToolOutlined, TeamOutlined, ApartmentOutlined, FileTextOutlined, BuildOutlined,
  KeyOutlined, TagOutlined, FileDoneOutlined, PayCircleOutlined, ClockCircleOutlined,
  CalculatorOutlined, AppstoreOutlined, BellOutlined, MessageOutlined, EyeOutlined,
  CheckOutlined
} from '@ant-design/icons'
import { Outlet, useLocation, useNavigate, Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useChat } from '../context/ChatContext'
import { authApi, noticeApi } from '../api'

const { Sider, Header, Content } = Layout

// 菜单 icon 字符串（data.sql 种子）→ antd 图标组件
const ICON_MAP = {
  setting: SettingOutlined, home: HomeOutlined, house: BankOutlined,
  list: UnorderedListOutlined, chart: BarChartOutlined, tool: ToolOutlined,
  user: UserOutlined, peoples: TeamOutlined, tree: ApartmentOutlined,
  log: FileTextOutlined, building: BuildOutlined, rent: KeyOutlined,
  sell: TagOutlined, order: FileDoneOutlined, money: PayCircleOutlined,
  time: ClockCircleOutlined, calculator: CalculatorOutlined,
  chat: MessageOutlined, monitor: EyeOutlined
}

function MenuIcon({ name }) {
  const Comp = ICON_MAP[name] || AppstoreOutlined
  return <Comp />
}

function joinPath(prefix, path) {
  if (!path) return prefix
  if (path.startsWith('/')) return path
  return `${prefix}/${path}`.replace(/\/{2,}/g, '/')
}

// 后端路由树 → antd Menu items（跳过 hidden；在线聊天菜单带会话未读徽标）
function buildItems(routers, prefix, unread = 0) {
  const items = []
  for (const r of routers || []) {
    if (r.hidden) continue
    const full = joinPath(prefix, r.path)
    const hasChildren = r.children && r.children.length > 0
    const title = r.meta?.title || r.name
    if (hasChildren) {
      items.push({
        key: full,
        icon: <MenuIcon name={r.meta?.icon} />,
        label: title,
        children: buildItems(r.children, full, unread)
      })
    } else {
      const isChatMenu = /\/chat$/.test(full)
      items.push({
        key: full,
        icon: <MenuIcon name={r.meta?.icon} />,
        label: isChatMenu ? (
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
            {title}
            <Badge count={unread} size="small" overflowCount={99} style={{ backgroundColor: '#ff4d4f' }} />
          </span>
        ) : title
      })
    }
  }
  return items
}

// 路径 → 菜单标题（面包屑用）
function buildTitleMap(routers, prefix, map = {}) {
  for (const r of routers || []) {
    const full = joinPath(prefix, r.path)
    if (r.meta?.title) map[full] = r.meta.title
    if (r.children) buildTitleMap(r.children, full, map)
  }
  return map
}

/**
 * 主布局：深色侧边栏（路由驱动）+ 顶栏（折叠/面包屑/通知铃铛/用户菜单）+ 内容区。
 * 未加载完显示 Spin；无登录态重定向 /login。
 */
export default function BasicLayout() {
  const { user, routers, loaded, clear } = useAuth()
  const { conversationUnread, noticeUnread, notices, refreshNotice } = useChat()
  const navigate = useNavigate()
  const location = useLocation()
  const [collapsed, setCollapsed] = useState(false)
  const [openKeys, setOpenKeys] = useState([])
  const [noticeOpen, setNoticeOpen] = useState(false)

  const menuItems = useMemo(() => buildItems(routers, '', conversationUnread), [routers, conversationUnread])
  const titleMap = useMemo(() => buildTitleMap(routers, ''), [routers])

  useEffect(() => {
    const segs = location.pathname.split('/').filter(Boolean)
    if (segs.length > 1) {
      const top = '/' + segs[0]
      setOpenKeys((prev) => (prev.includes(top) ? prev : [...prev, top]))
    }
  }, [location.pathname])

  if (!loaded) {
    return (
      <div style={{ height: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <Spin size="large" tip="加载中..." />
      </div>
    )
  }
  if (!user) {
    return <Navigate to="/login" replace />
  }

  const crumbs = location.pathname.split('/').filter(Boolean)
  const breadcrumbItems = [{ title: <a onClick={() => navigate('/')}>首页</a> }]
  let acc = ''
  for (const seg of crumbs) {
    acc += '/' + seg
    breadcrumbItems.push({ title: titleMap[acc] || seg })
  }

  const handleLogout = async () => {
    try {
      await authApi.logout()
    } catch (e) { /* 忽略登出接口异常，本地态照常清理 */ }
    clear()
    navigate('/login', { replace: true })
  }

  const userMenu = {
    items: [
      { key: 'profile', icon: <UserOutlined />, label: '个人中心' },
      { key: 'logout', icon: <LogoutOutlined />, label: '退出登录', danger: true }
    ],
    onClick: ({ key }) => {
      if (key === 'profile') navigate('/profile')
      if (key === 'logout') handleLogout()
    }
  }

  const onReadAll = async () => {
    await noticeApi.readAll()
    refreshNotice()
  }

  const onOpenNotice = async (n) => {
    setNoticeOpen(false)
    if (n.readFlag === 0) {
      noticeApi.read(n.id).then(refreshNotice).catch(() => {})
    }
    // 按 biz_type / 内容跳转对应订单或预约页面（biz_type 仅区分业务类别，租房/售房由通知文案区分）
    if (n.bizType === 'appointment_new' || n.bizType === 'appointment_processed') {
      navigate('/order/appointment')
    } else if ((n.content || '').includes('售房')) {
      navigate('/order/sellOrder')
    } else {
      navigate('/order/leaseOrder')
    }
  }

  const noticePanel = (
    <div style={{ width: 320, background: '#fff', borderRadius: 8, boxShadow: '0 3px 12px rgba(0,0,0,0.12)' }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '10px 14px' }}>
        <b>消息通知</b>
        {noticeUnread > 0 && (
          <Button type="link" size="small" icon={<CheckOutlined />} onClick={onReadAll}>全部已读</Button>
        )}
      </div>
      <Divider style={{ margin: 0 }} />
      <div style={{ maxHeight: 360, overflowY: 'auto' }}>
        {notices.length === 0 ? (
          <Empty description="暂无通知" image={Empty.PRESENTED_IMAGE_SIMPLE} style={{ margin: '24px 0' }} />
        ) : notices.map((n) => (
          <div
            key={n.id}
            onClick={() => onOpenNotice(n)}
            style={{
              padding: '10px 14px', cursor: 'pointer', borderBottom: '1px solid #f0f0f0',
              background: n.readFlag === 0 ? '#f0f7ff' : '#fff'
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8 }}>
              <span style={{ fontWeight: n.readFlag === 0 ? 600 : 400 }}>{n.title}</span>
              {n.readFlag === 0 && <Badge status="processing" />}
            </div>
            <div style={{ color: '#555', fontSize: 12, marginTop: 4 }}>{n.content}</div>
            <div style={{ color: '#999', fontSize: 11, marginTop: 4 }}>{n.createTime}</div>
          </div>
        ))}
      </div>
    </div>
  )

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider trigger={null} collapsible collapsed={collapsed} width={220} theme="dark">
        <div
          style={{
            height: 56, color: '#fff', display: 'flex', alignItems: 'center',
            justifyContent: 'center', fontWeight: 600, fontSize: collapsed ? 13 : 16,
            whiteSpace: 'nowrap', overflow: 'hidden', letterSpacing: 1
          }}
        >
          {collapsed ? '二手房' : '二手房租售管理系统'}
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          openKeys={openKeys}
          onOpenChange={setOpenKeys}
          items={menuItems}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header
          style={{
            background: '#fff', padding: '0 16px', height: 56, lineHeight: '56px',
            display: 'flex', alignItems: 'center', justifyContent: 'space-between'
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <Button
              type="text"
              icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
              onClick={() => setCollapsed(!collapsed)}
            />
            <Breadcrumb items={breadcrumbItems} />
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 18 }}>
            <Dropdown
              open={noticeOpen}
              onOpenChange={(open) => {
                setNoticeOpen(open)
                if (open) refreshNotice()
              }}
              dropdownRender={() => noticePanel}
              trigger={['click']}
              placement="bottomRight"
            >
              <Badge count={noticeUnread} size="small" offset={[-2, 2]}>
                <Button type="text" icon={<BellOutlined style={{ fontSize: 18 }} />} aria-label="消息通知" />
              </Badge>
            </Dropdown>
            <Dropdown menu={userMenu}>
              <div style={{ cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 8 }}>
                <Avatar src={user.avatar || undefined} icon={<UserOutlined />} />
                <span>{user.nickname || user.username}</span>
              </div>
            </Dropdown>
          </div>
        </Header>
        <Content style={{ margin: 16, overflow: 'auto' }}>
          <div style={{ background: '#fff', padding: 16, minHeight: 'calc(100vh - 88px)', borderRadius: 8 }}>
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  )
}
