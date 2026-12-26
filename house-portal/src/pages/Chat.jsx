import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { chatApi } from '../api/chat'
import { useAuth } from '../context/AuthContext'
import { useChat } from '../context/ChatContext'
import { toast } from '../api/request'
import { fmtTime } from '../utils/format'

/** 房源卡片消息渲染（content 为发送时刻固化的 HouseCard JSON 快照） */
function HouseCardMessage({ content }) {
  let card = null
  try { card = JSON.parse(content) } catch (e) { card = null }
  if (!card) return <span className="text-xs text-ink-3">[房源卡片]</span>
  return (
    <div className="w-56 overflow-hidden rounded-lg border border-line bg-white">
      {card.imageUrl && <img src={card.imageUrl} alt="" className="h-24 w-full object-cover" />}
      <div className="p-2.5">
        <div className="truncate text-xs font-medium text-ink-1">{card.address}</div>
        <div className="mt-1 flex items-baseline justify-between">
          <span className="text-sm font-bold text-price">
            ¥{card.houseKind === 'sell' ? `${(card.price / 10000).toFixed(card.price % 10000 === 0 ? 0 : 1)}万` : Number(card.price).toLocaleString() + '/月'}
          </span>
          <span className="text-[10px] text-ink-3">{card.layout} · {card.houseSize}㎡</span>
        </div>
        {card.status !== 1 && <div className="mt-1 text-[10px] text-ink-3">发送时刻状态：已下架/未上架</div>}
      </div>
    </div>
  )
}

/** 在线咨询页：左会话列表 + 右消息面板（REST 发送 + STOMP 接收） */
export default function Chat() {
  const { loaded, isLogin, user } = useAuth()
  const { connected, subscribeEvent, sendMessage, markRead } = useChat()
  const [params, setParams] = useSearchParams()
  const [conversations, setConversations] = useState(null)
  const [messages, setMessages] = useState(null)
  const [draft, setDraft] = useState('')
  const [sending, setSending] = useState(false)
  const scrollRef = useRef(null)

  const currentId = params.get('conversationId') ? Number(params.get('conversationId')) : null

  const loadConversations = () => {
    chatApi.conversationList().then((r) => setConversations(r.data || [])).catch(() => setConversations([]))
  }
  useEffect(() => { if (isLogin) loadConversations() }, [isLogin])

  const loadMessages = (cid) => {
    if (!cid) { setMessages(null); return }
    chatApi.messageList(cid, { pageNum: 1, pageSize: 30 })
      .then((r) => {
        const records = (r.data?.records || []).slice().reverse() // 接口倒序 → 正序渲染
        setMessages(records)
        markRead(cid)
      })
      .catch(() => setMessages([]))
  }
  useEffect(() => { loadMessages(currentId) }, [currentId])

  // WS 推送：有新消息/已读回执时刷新当前会话
  useEffect(() => {
    return subscribeEvent((type) => {
      if (type === 'messages' || type === 'read') {
        loadMessages(currentId)
        loadConversations()
      }
    })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [subscribeEvent, currentId])

  useEffect(() => {
    if (scrollRef.current) scrollRef.current.scrollTop = scrollRef.current.scrollHeight
  }, [messages])

  const select = (cid) => setParams(cid ? { conversationId: String(cid) } : {})

  const send = () => {
    const text = draft.trim()
    if (!text || !currentId || sending) return
    setSending(true)
    sendMessage({ conversationId: currentId, msgType: 'text', content: text })
      .then((vo) => {
        setMessages((ms) => [...(ms || []), vo])
        setDraft('')
        loadConversations()
      })
      .catch(() => {})
      .finally(() => setSending(false))
  }

  if (!loaded) return null
  if (!isLogin) {
    return (
      <div className="mx-auto max-w-[1200px] px-4 py-20 text-center">
        <div className="text-sm text-ink-2">在线咨询需要登录</div>
        <Link to="/login?redirect=%2Fchat" className="btn-primary mt-4 h-10 px-6 text-sm">去登录</Link>
      </div>
    )
  }

  const current = (conversations || []).find((c) => c.id === currentId)

  return (
    <div className="mx-auto flex w-full max-w-[1200px] flex-col gap-4 px-4 py-6 lg:flex-row">
      {/* 会话列表 */}
      <aside className="card w-full overflow-hidden lg:w-80 lg:shrink-0">
        <div className="border-b border-line px-4 py-3 text-sm font-semibold text-ink-1">
          我的会话
          {!connected && <span className="ml-2 text-xs font-normal text-ink-3">连接中…</span>}
        </div>
        <div className="max-h-[60vh] overflow-y-auto">
          {conversations == null && <div className="py-10 text-center text-xs text-ink-3">加载中…</div>}
          {conversations != null && conversations.length === 0 && (
            <div className="px-4 py-10 text-center text-xs leading-5 text-ink-3">
              暂无会话<br />在房源详情页点「在线咨询」发起
            </div>
          )}
          {conversations != null && conversations.map((c) => (
            <button key={c.id} type="button" onClick={() => select(c.id)}
              className={`flex w-full items-center gap-3 border-b border-line px-4 py-3 text-left transition-colors ${c.id === currentId ? 'bg-tint' : 'hover:bg-input'}`}>
              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-steel text-sm font-semibold text-white">
                {(c.otherNickname || '?')[0]}
              </span>
              <span className="min-w-0 flex-1">
                <span className="flex items-center justify-between gap-2">
                  <span className="truncate text-sm font-medium text-ink-1">{c.otherNickname}</span>
                  <span className="shrink-0 text-[10px] text-ink-3">{fmtTime(c.lastMsgTime, 'MM-DD HH:mm')}</span>
                </span>
                <span className="mt-0.5 flex items-center justify-between gap-2">
                  <span className="truncate text-xs text-ink-3">{c.lastMessage || '（会话）'}</span>
                  {c.unreadCount > 0 && (
                    <span className="flex h-4 min-w-4 items-center justify-center rounded-full bg-price px-1 text-[10px] text-white">{c.unreadCount}</span>
                  )}
                </span>
              </span>
            </button>
          ))}
        </div>
      </aside>

      {/* 消息面板 */}
      <section className="card flex min-h-[60vh] flex-1 flex-col overflow-hidden">
        {!current ? (
          <div className="flex flex-1 items-center justify-center text-sm text-ink-3">选择左侧会话开始聊天</div>
        ) : (
          <>
            <div className="flex items-center justify-between border-b border-line px-4 py-3">
              <span className="text-sm font-semibold text-ink-1">
                {current.otherNickname}
                <span className="pill ml-2">{current.houseKind === 'lease' ? '租房' : current.houseKind === 'sell' ? '售房' : '会话'}</span>
              </span>
              <button type="button" className="text-xs text-ink-3 hover:text-price"
                onClick={() => { chatApi.hideConversation(current.id).then(() => { loadConversations(); select(null) }).catch(() => {}) }}>
                隐藏会话
              </button>
            </div>
            <div ref={scrollRef} className="flex-1 space-y-3 overflow-y-auto bg-page p-4">
              {messages == null && <div className="py-10 text-center text-xs text-ink-3">加载中…</div>}
              {messages != null && messages.length === 0 && (
                <div className="py-10 text-center text-xs text-ink-3">打个招呼聊聊房源吧</div>
              )}
              {messages != null && messages.map((m) => {
                const mine = m.senderId === user?.id || m.senderId === user?.userId
                if (m.recallFlag === 1) {
                  return <div key={m.id} className="text-center text-[10px] text-ink-3">消息已撤回</div>
                }
                return (
                  <div key={m.id} className={`flex ${mine ? 'justify-end' : 'justify-start'}`}>
                    <div className={`max-w-[70%] ${mine ? 'items-end' : 'items-start'} flex flex-col gap-1`}>
                      <div className={`rounded-xl px-3 py-2 text-sm leading-6 ${mine ? 'bg-navy text-white' : 'bg-white text-ink-1'}`}>
                        {m.msgType === 'house' ? <HouseCardMessage content={m.content} /> : m.content}
                      </div>
                      <div className="flex items-center gap-2 text-[10px] text-ink-3">
                        <span>{fmtTime(m.createTime, 'HH:mm')}</span>
                        {mine && <span>{m.readFlag ? '已读' : '未读'}</span>}
                      </div>
                    </div>
                  </div>
                )
              })}
            </div>
            <div className="flex items-end gap-2 border-t border-line p-3">
              <textarea
                className="input-box h-16 flex-1 resize-none py-2"
                placeholder="输入消息，Enter 发送"
                value={draft}
                onChange={(e) => setDraft(e.target.value)}
                onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send() } }}
              />
              <button type="button" disabled={sending || !draft.trim()} className="btn-primary h-10 px-5 text-sm" onClick={send}>
                发送
              </button>
            </div>
          </>
        )}
      </section>
    </div>
  )
}