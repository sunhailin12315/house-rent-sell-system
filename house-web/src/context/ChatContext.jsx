import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { message } from 'antd'
import { useNavigate } from 'react-router-dom'
import { useAuth } from './AuthContext'
import { chatApi, noticeApi } from '../api'

/**
 * 全局 STOMP 长连接上下文：
 * - 登录态就绪后连接 /ws?token=xxx（原生 WebSocket，不引入 sockjs）
 * - 订阅 /user/queue/{messages,notice,read,recall} 四类服务端推送
 * - 维护会话未读总数（侧边栏徽标）与通知未读数（顶栏铃铛）
 * - 服务端以 4001 断开（令牌失效/顶替）时提示并清登录态跳转 /login
 */
const ChatContext = createContext(null)

export function ChatProvider({ children }) {
  const { user, loaded, hasPerm, clear } = useAuth()
  const navigate = useNavigate()
  const [connected, setConnected] = useState(false)
  const [conversationUnread, setConversationUnread] = useState(0)
  const [noticeUnread, setNoticeUnread] = useState(0)
  const [notices, setNotices] = useState([])

  const clientRef = useRef(null)
  const listenersRef = useRef(new Set())
  const hasChatPermRef = useRef(false)
  hasChatPermRef.current = hasPerm('chat:conversation:list')

  const emit = useCallback((type, payload) => {
    listenersRef.current.forEach((fn) => {
      try {
        fn(type, payload)
      } catch (e) {
        console.error('聊天事件回调异常', e)
      }
    })
  }, [])

  const subscribeEvent = useCallback((fn) => {
    listenersRef.current.add(fn)
    return () => listenersRef.current.delete(fn)
  }, [])

  // 防止重复处理强制断开（force-disconnect 消息和 WS close 事件可能同时到达）
  const forceDisconnectHandledRef = useRef(false)

  const handleForceDisconnect = useCallback((client, reason) => {
    if (forceDisconnectHandledRef.current) {
      return // 已处理过，跳过
    }
    forceDisconnectHandledRef.current = true
    
    // 停止自动重连并跳转登录
    client.autoReconnect = false
    client.deactivate()
    clientRef.current = null
    localStorage.removeItem('house-token')
    clear()
    message.error(reason)
    navigate('/login', { replace: true })
  }, [clear, navigate])

  const refreshUnread = useCallback(async () => {
    if (!hasChatPermRef.current) {
      setConversationUnread(0)
      return
    }
    try {
      const res = await chatApi.conversationList()
      const total = (res.data || []).reduce((sum, c) => sum + (c.unreadCount || 0), 0)
      setConversationUnread(total)
    } catch (e) {
      // 未读刷新失败不打断主流程
    }
  }, [])

  const refreshNotice = useCallback(async () => {
    try {
      const [cntRes, listRes] = await Promise.all([
        noticeApi.unreadCount(),
        noticeApi.list({ pageNum: 1, pageSize: 10 })
      ])
      setNoticeUnread(cntRes.data?.count || 0)
      setNotices(listRes.data?.records || [])
    } catch (e) {
      // 通知刷新失败不打断主流程
    }
  }, [])

  // 登录态就绪建立长连接；登出/令牌失效断开
  useEffect(() => {
    if (!loaded) return undefined
    if (!user) {
      setConnected(false)
      setConversationUnread(0)
      setNoticeUnread(0)
      setNotices([])
      forceDisconnectHandledRef.current = false // 重置标志，允许下次强制断开处理
      if (clientRef.current) {
        clientRef.current.deactivate()
        clientRef.current = null
      }
      return undefined
    }
    
    // 用户登录时重置标志
    forceDisconnectHandledRef.current = false

    refreshUnread()
    refreshNotice()

    const token = localStorage.getItem('house-token')
    if (!token) return undefined
    const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    const client = new Client({
      brokerURL: `${wsProtocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
      reconnectDelay: 3000,
      heartbeatIncoming: 0,
      heartbeatOutgoing: 0,
      onConnect: () => {
        setConnected(true)
        client.subscribe('/user/queue/messages', (frame) => {
          const body = JSON.parse(frame.body)
          emit('messages', body)
          refreshUnread()
        })
        client.subscribe('/user/queue/recall', (frame) => {
          const body = JSON.parse(frame.body)
          emit('recall', body)
          refreshUnread()
        })
        client.subscribe('/user/queue/read', (frame) => {
          const body = JSON.parse(frame.body)
          emit('read', body)
          refreshUnread()
        })
        client.subscribe('/user/queue/notice', (frame) => {
          const body = JSON.parse(frame.body)
          emit('notice', body)
          refreshNotice()
        })
        // 订阅强制断开消息（令牌失效/登录顶替时服务端推送，作为即时提示的补充通道）
        client.subscribe('/user/queue/force-disconnect', (frame) => {
          const body = JSON.parse(frame.body)
          console.warn('收到强制断开消息:', body)
          handleForceDisconnect(client, body.reason || '账号已下线，请重新登录')
        })
        // 重连后补齐离线期间的业务通知与未读数
        refreshUnread()
        refreshNotice()
        // 通知聊天页：连接（重）建立成功，刷新当前会话消息与未读数，弥补断连期间的消息缺口
        emit('connected', {})
      },
      onDisconnect: () => setConnected(false),
      onWebSocketClose: (event) => {
        setConnected(false)
        if (event && event.code === 4001) {
          // 兜底通道：连接以 4001 关闭时同样按「账号已下线」处理。
          // 说明：Spring 公共 STOMP API 不支持服务端直接关闭底层 socket，正常情况下失效信号
          // 以 /user/queue/force-disconnect 消息帧为准；此分支作为连接被以 4001 关闭时的兜底，
          // 与消息帧通道共用 handleForceDisconnect（内部去重，不会重复弹窗/跳转）。
          handleForceDisconnect(client, '账号已下线，请重新登录')
        }
      }
    })
    client.activate()
    clientRef.current = client
    return () => {
      client.deactivate()
      if (clientRef.current === client) clientRef.current = null
      setConnected(false)
    }
  }, [loaded, user, clear, navigate, emit, refreshUnread, refreshNotice])

  /**
   * 发送消息（REST，不依赖实时连接）。
   * 服务端走 Spring Security 鉴权（令牌失效 401）并做会话成员校验；成功后返回落库的消息 VO，
   * 调用方用它即时更新本地消息列表。STOMP 推送继续承担对方的实时接收。
   */
  const sendMessage = useCallback(async (dto) => {
    const res = await chatApi.send(dto)
    return res.data
  }, [])

  /** 撤回消息（REST，不依赖实时连接；服务端强校验本人 + 2 分钟窗口） */
  const recallMessage = useCallback(async (dto) => {
    await chatApi.recall(dto)
  }, [])

  /** 标记会话已读（服务端推进水位并给对方推已读帧） */
  const markRead = useCallback(async (conversationId) => {
    await chatApi.markRead(conversationId)
    refreshUnread()
  }, [refreshUnread])

  const value = {
    connected, conversationUnread, noticeUnread, notices,
    refreshUnread, refreshNotice, subscribeEvent,
    sendMessage, recallMessage, markRead
  }
  return <ChatContext.Provider value={value}>{children}</ChatContext.Provider>
}

export const useChat = () => useContext(ChatContext)
