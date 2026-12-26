import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { useNavigate } from 'react-router-dom'
import { useAuth } from './AuthContext'
import { chatApi } from '../api/chat'
import { toast } from '../api/request'
import { TOKEN_KEY } from '../utils/constants'

const ChatContext = createContext(null)

/**
 * 门户全局 STOMP 长连接上下文（移植 house-web ChatContext，去权限门与通知中心部分）：
 * - 登录态就绪后连接 /ws?token=xxx（原生 WebSocket + STOMP，握手令牌走查询参数）
 * - 订阅 /user/queue/{messages,read,force-disconnect}
 * - 维护会话未读总数（顶栏聊天徽标）
 * - 服务端 4001 断开/强制断开消息 = 账号已下线 → 清登录态跳登录
 */
export function ChatProvider({ children }) {
  const { loaded, user, logout } = useAuth()
  const navigate = useNavigate()
  const [connected, setConnected] = useState(false)
  const [conversationUnread, setConversationUnread] = useState(0)

  const clientRef = useRef(null)
  const listenersRef = useRef(new Set())
  const forceDisconnectHandledRef = useRef(false)

  const emit = useCallback((type, payload) => {
    listenersRef.current.forEach((fn) => {
      try { fn(type, payload) } catch (e) { console.error('聊天事件回调异常', e) }
    })
  }, [])

  const subscribeEvent = useCallback((fn) => {
    listenersRef.current.add(fn)
    return () => listenersRef.current.delete(fn)
  }, [])

  const refreshUnread = useCallback(async () => {
    try {
      const res = await chatApi.conversationList()
      const total = (res.data || []).reduce((sum, c) => sum + (c.unreadCount || 0), 0)
      setConversationUnread(total)
    } catch (e) { /* 未读刷新失败不打断主流程 */ }
  }, [])

  const handleForceDisconnect = useCallback((client, reason) => {
    if (forceDisconnectHandledRef.current) return
    forceDisconnectHandledRef.current = true
    client.autoReconnect = false
    client.deactivate()
    clientRef.current = null
    toast(reason || '账号已下线，请重新登录')
    logout().then(() => navigate('/login', { replace: true }))
  }, [logout, navigate])

  useEffect(() => {
    if (!loaded) return undefined
    if (!user) {
      setConnected(false)
      setConversationUnread(0)
      forceDisconnectHandledRef.current = false
      if (clientRef.current) { clientRef.current.deactivate(); clientRef.current = null }
      return undefined
    }
    forceDisconnectHandledRef.current = false
    refreshUnread()

    const token = localStorage.getItem(TOKEN_KEY)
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
          emit('messages', JSON.parse(frame.body))
          refreshUnread()
        })
        client.subscribe('/user/queue/read', (frame) => {
          emit('read', JSON.parse(frame.body))
          refreshUnread()
        })
        client.subscribe('/user/queue/force-disconnect', (frame) => {
          handleForceDisconnect(client, JSON.parse(frame.body).reason)
        })
        refreshUnread()
        emit('connected', {})
      },
      onDisconnect: () => setConnected(false),
      onWebSocketClose: (event) => {
        setConnected(false)
        if (event && event.code === 4001) {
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
  }, [loaded, user, emit, refreshUnread, handleForceDisconnect])

  /** 发送消息（REST，不依赖实时连接；返回落库 VO 供调用方即时上屏） */
  const sendMessage = useCallback(async (dto) => {
    const res = await chatApi.send(dto)
    return res.data
  }, [])

  const markRead = useCallback(async (conversationId) => {
    await chatApi.markRead(conversationId)
    refreshUnread()
  }, [refreshUnread])

  const value = { connected, conversationUnread, subscribeEvent, sendMessage, markRead, refreshUnread }
  return <ChatContext.Provider value={value}>{children}</ChatContext.Provider>
}

export const useChat = () => useContext(ChatContext)