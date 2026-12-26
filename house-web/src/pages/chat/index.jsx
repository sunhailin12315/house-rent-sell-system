import { useCallback, useEffect, useRef, useState } from 'react'
import {
  Card, List, Input, Button, Space, Tag, Avatar, Badge, message as antMessage,
  Modal, Upload, Empty, Popconfirm, Popover, Spin, Image, Descriptions, Select
} from 'antd'
import {
  SendOutlined, PictureOutlined, HomeOutlined, DeleteOutlined,
  RollbackOutlined, CheckOutlined, CheckCircleOutlined, UploadOutlined
} from '@ant-design/icons'
import dayjs from 'dayjs'
import { chatApi, uploadFile } from '../../api'
import { useAuth } from '../../context/AuthContext'
import { useChat } from '../../context/ChatContext'
import { useLocation, useNavigate } from 'react-router-dom'

const { TextArea } = Input

const ROLE_LABEL = { MEMBER: '会员', AGENT: '经纪人', OWNER: '房主', ADMIN: '管理员' }
const HOUSE_STATUS = { 0: '待审核', 1: '已上架', 2: '审核拒绝', 3: '已下架' }
const RECALL_WINDOW_MS = 2 * 60 * 1000

function formatTime(v) {
  return v ? dayjs(v).format('MM-DD HH:mm') : ''
}

function fullTime(v) {
  return v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : ''
}

/** 房源卡片消息：展示发送时快照，事后改价/下架不影响历史内容 */
function HouseCardBubble({ content, onDetail, mine }) {
  let card
  try {
    card = JSON.parse(content)
  } catch (e) {
    return <span>[房源卡片]</span>
  }
  const offShelf = card.status !== 1
  return (
    <div
      onClick={() => onDetail(card)}
      style={{
        width: 240, background: mine ? '#fff' : '#fff', borderRadius: 6,
        border: '1px solid #e8e8e8', overflow: 'hidden', cursor: 'pointer',
        opacity: offShelf ? 0.65 : 1
      }}
    >
      {card.imageUrl ? (
        <Image src={card.imageUrl} width="100%" height={110} style={{ objectFit: 'cover' }} preview={false} />
      ) : (
        <div style={{ height: 80, display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#f5f5f5', color: '#999' }}>
          <HomeOutlined style={{ fontSize: 24, marginRight: 6 }} /> 房源卡片
        </div>
      )}
      <div style={{ padding: '8px 10px' }}>
        <div style={{ fontWeight: 600, fontSize: 13, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
          {card.address || '房源信息'}
        </div>
        <div style={{ color: '#cf1322', fontWeight: 600, marginTop: 4 }}>
          {card.price != null ? `¥${Number(card.price).toLocaleString()}${card.houseKind === 'lease' ? '/月' : ''}` : '-'}
        </div>
        <div style={{ color: '#888', fontSize: 12, marginTop: 2 }}>
          {[card.layout, card.houseSize != null ? `${card.houseSize}㎡` : null].filter(Boolean).join(' · ') || card.houseKind}
        </div>
        {offShelf && <Tag color="default" style={{ marginTop: 6 }}>已下架/已售</Tag>}
      </div>
    </div>
  )
}

/**
 * 在线聊天页：左侧会话列表 + 右侧聊天窗口。
 * 实时帧由 ChatContext 全局订阅，本页通过 subscribeEvent 增量更新当前会话消息。
 */
export default function ChatPage() {
  const { user, hasPerm } = useAuth()
  const { connected, subscribeEvent, sendMessage, recallMessage, markRead, refreshUnread } = useChat()
  const navigate = useNavigate()
  const location = useLocation()

  const [conversations, setConversations] = useState([])
  const [activeId, setActiveId] = useState(null)
  const [messages, setMessages] = useState([])
  const [pageNum, setPageNum] = useState(1)
  const [hasMore, setHasMore] = useState(false)
  const [loadingList, setLoadingList] = useState(false)
  const [loadingMsg, setLoadingMsg] = useState(false)
  const [input, setInput] = useState('')
  const [sellerHouses, setSellerHouses] = useState([])
  const [cardOpen, setCardOpen] = useState(false)
  const [selectedHouse, setSelectedHouse] = useState(null)
  const [cardDetail, setCardDetail] = useState(null)
  const [liveStatus, setLiveStatus] = useState(null)
  // 是否曾经连接成功过：用于区分「首次连接中」与「断线重连中」（后者提示仍可发送）
  const [wasConnected, setWasConnected] = useState(false)

  const activeIdRef = useRef(null)
  activeIdRef.current = activeId
  const meId = user?.id

  useEffect(() => {
    if (connected) setWasConnected(true)
  }, [connected])

  const loadConversations = useCallback(async () => {
    setLoadingList(true)
    try {
      const res = await chatApi.conversationList()
      setConversations(res.data || [])
      return res.data || []
    } finally {
      setLoadingList(false)
    }
  }, [])

  const loadMessages = useCallback(async (conversationId, page = 1, append = false) => {
    if (!conversationId) return
    setLoadingMsg(true)
    try {
      const res = await chatApi.messageList(conversationId, { pageNum: page, pageSize: 30 })
      const records = (res.data?.records || []).slice().reverse()
      setMessages((prev) => (append ? [...records, ...prev] : records))
      setHasMore((page * 30) < (res.data?.total || 0))
      setPageNum(page)
    } finally {
      setLoadingMsg(false)
    }
  }, [])

  // 增量追加一条消息到当前会话（按 id 去重、按 id 升序），用于 REST 发送响应与 STOMP 推送共用
  const appendMessage = useCallback((vo) => {
    if (!vo || vo.conversationId !== activeIdRef.current) return
    setMessages((prev) => {
      if (prev.some((m) => m.id === vo.id)) return prev
      return [...prev, vo].sort((a, b) => a.id - b.id)
    })
  }, [])

  // URL 参数 ?target=&houseId=&houseKind= 自动发起/打开会话
  useEffect(() => {
    const params = new URLSearchParams(location.search)
    const target = params.get('target')
    if (!target) return
    const dto = {
      target: Number(target),
      houseId: params.get('houseId') ? Number(params.get('houseId')) : undefined,
      houseKind: params.get('houseKind') || undefined
    }
    chatApi.startConversation(dto).then((res) => {
      const conv = res.data
      loadConversations()
      setActiveId(conv.id)
      loadMessages(conv.id, 1, false)
      markRead(conv.id).catch(() => {})
      navigate('/chat', { replace: true })
    }).catch(() => navigate('/chat', { replace: true }))
  }, [location.search, navigate, loadConversations, loadMessages, markRead])

  useEffect(() => {
    if (!hasPerm('chat:conversation:list')) return
    loadConversations().then((list) => {
      if (!activeIdRef.current && list.length > 0) {
        setActiveId(list[0].id)
      }
    })
  }, [hasPerm, loadConversations])

  useEffect(() => {
    if (!activeId) {
      setMessages([])
      return
    }
    loadMessages(activeId, 1, false)
    markRead(activeId).catch(() => {})
  }, [activeId, loadMessages, markRead])

  // 卖方打开房源卡片选择器时加载自有已上架房源
  useEffect(() => {
    if (cardOpen && hasPerm('chat:conversation:add')) {
      chatApi.sellerHouses().then((res) => setSellerHouses(res.data || [])).catch(() => {})
    }
  }, [cardOpen, hasPerm])

  // 订阅全局 STOMP 事件帧，增量更新当前会话
  useEffect(() => subscribeEvent((type, payload) => {
    if (type === 'messages') {
      if (payload.conversationId === activeIdRef.current) {
        appendMessage(payload)
        markRead(activeIdRef.current).catch(() => {})
      }
      loadConversations()
    } else if (type === 'recall') {
      if (payload.conversationId === activeIdRef.current) {
        setMessages((prev) => prev.map((m) =>
          m.id === payload.messageId ? { ...m, recallFlag: 1, content: null } : m))
      }
      loadConversations()
    } else if (type === 'read') {
      if (payload.conversationId === activeIdRef.current && payload.readerId !== meId) {
        setMessages((prev) => prev.map((m) =>
          m.senderId === meId && m.id <= payload.lastReadMessageId ? { ...m, readFlag: true } : m))
      }
      refreshUnread()
    } else if (type === 'connected') {
      // 连接（重）建立成功：刷新当前会话消息与未读数，弥补断连期间的消息缺口
      if (activeIdRef.current) {
        loadMessages(activeIdRef.current, 1, false)
        markRead(activeIdRef.current).catch(() => {})
      }
      refreshUnread()
      loadConversations()
    }
  }), [subscribeEvent, loadConversations, loadMessages, markRead, refreshUnread, meId, appendMessage])

  if (!hasPerm('chat:conversation:list')) {
    return <Empty description="没有权限访问在线聊天" />
  }

  const active = conversations.find((c) => c.id === activeId) || null

  const onSelect = (id) => {
    setActiveId(id)
    markRead(id).catch(() => {})
  }

  const onSendText = async () => {
    const text = input.trim()
    if (!text || !activeId) return
    try {
      const vo = await sendMessage({ conversationId: activeId, msgType: 'text', content: text })
      setInput('')
      appendMessage(vo) // 用 REST 响应即时上屏（不依赖 STOMP 回显，断连时也能看到自己发出的消息）
      loadConversations()
    } catch (e) {
      // 错误提示已由 request 拦截器展示（含令牌失效 401）
    }
  }

  const onUploadImage = async (file) => {
    try {
      const res = await uploadFile(file)
      const vo = await sendMessage({ conversationId: activeId, msgType: 'image', content: res.data })
      appendMessage(vo)
      loadConversations()
    } catch (e) {
      // 错误提示已由 request 拦截器展示
    }
    return false
  }

  const onSendHouseCard = async () => {
    if (!selectedHouse || !activeId) return
    const payload = {
      conversationId: activeId,
      msgType: 'house',
      houseId: selectedHouse.id,
      houseKind: selectedHouse.houseKind
    }
    try {
      const vo = await sendMessage(payload)
      setCardOpen(false)
      setSelectedHouse(null)
      appendMessage(vo)
      loadConversations()
    } catch (e) {
      // 错误提示已由 request 拦截器展示
    }
  }

  const onRecall = async (id) => {
    try {
      await recallMessage({ messageId: id })
      // REST 撤回成功后本地即时标记（STOMP 撤回帧到达时会幂等地再次标记）
      setMessages((prev) => prev.map((m) =>
        m.id === id ? { ...m, recallFlag: 1, content: null } : m))
      loadConversations()
    } catch (e) {
      // 错误提示已由 request 拦截器展示（含超窗/非本人/令牌失效）
    }
  }

  const onHide = async (id) => {
    await chatApi.hideConversation(id)
    const remain = await loadConversations()
    if (activeId === id) {
      setActiveId(remain[0]?.id || null)
    }
  }

  const onOpenCardDetail = async (card) => {
    setCardDetail(card)
    setLiveStatus(null)
    try {
      const res = await chatApi.houseStatus(card.houseKind, card.houseId)
      setLiveStatus(res.data || null)
    } catch (e) {
      setLiveStatus(null)
    }
  }

  const canRecall = (m) => {
    if (m.senderId !== meId || m.recallFlag === 1) return false
    const t = m.createTime ? dayjs(m.createTime).valueOf() : 0
    return Date.now() - t <= RECALL_WINDOW_MS
  }

  const renderBubble = (m) => {
    const mine = m.senderId === meId
    const recalled = m.recallFlag === 1
    const content = recalled ? (
      <span style={{ color: '#999', fontStyle: 'italic' }}>撤回了一条消息</span>
    ) : m.msgType === 'image' ? (
      <Image src={m.content} width={180} style={{ borderRadius: 4 }} />
    ) : m.msgType === 'house' ? (
      <HouseCardBubble content={m.content} mine={mine} onDetail={onOpenCardDetail} />
    ) : (
      <div style={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>{m.content}</div>
    )

    return (
      <div key={m.id} style={{ display: 'flex', justifyContent: mine ? 'flex-end' : 'flex-start', marginBottom: 14 }}>
        {!mine && <Avatar size={30} src={m.senderAvatar || undefined} style={{ marginRight: 8, flexShrink: 0 }}>{m.senderNickname?.[0] || '?'}</Avatar>}
        <div style={{ maxWidth: '68%', textAlign: mine ? 'right' : 'left' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, justifyContent: mine ? 'flex-end' : 'flex-start', marginBottom: 3 }}>
            <span style={{ fontSize: 12, color: '#999' }}>{m.senderNickname || ''}</span>
            <span style={{ fontSize: 11, color: '#bbb' }}>{formatTime(m.createTime)}</span>
          </div>
          <div
            style={{
              display: 'inline-block', padding: m.msgType === 'house' ? 0 : '8px 12px',
              borderRadius: 8, background: mine ? '#e6f4ff' : '#f5f5f5',
              textAlign: 'left', color: '#222', fontSize: 14
            }}
          >
            {content}
          </div>
          <div style={{ marginTop: 2, fontSize: 11, color: '#aaa' }}>
            {mine && !recalled && (
              m.readFlag ? <span><CheckCircleOutlined style={{ color: '#52c41a' }} /> 已读</span> : <span><CheckOutlined /> 已送达</span>
            )}
            {mine && canRecall(m) && (
              <Button type="link" size="small" style={{ padding: '0 6px', height: 18, fontSize: 11 }}
                icon={<RollbackOutlined />} onClick={() => onRecall(m.id)}>撤回</Button>
            )}
          </div>
        </div>
      </div>
    )
  }

  return (
    <div style={{ display: 'flex', height: 'calc(100vh - 140px)', minHeight: 520 }}>
      {/* 左侧会话列表 */}
      <div style={{ width: 280, borderRight: '1px solid #f0f0f0', display: 'flex', flexDirection: 'column' }}>
        <div style={{ padding: '10px 12px', borderBottom: '1px solid #f0f0f0', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <b>会话列表</b>
          {connected ? (
            <Tag color="green">已连接</Tag>
          ) : wasConnected ? (
            <Tag color="orange">连接中断</Tag>
          ) : (
            <Tag color="default">连接中</Tag>
          )}
        </div>
        <div style={{ flex: 1, overflowY: 'auto' }}>
          <Spin spinning={loadingList}>
            {conversations.length === 0 ? (
              <Empty description="暂无会话，可从房源页联系卖家" image={Empty.PRESENTED_IMAGE_SIMPLE} style={{ marginTop: 40 }} />
            ) : (
              <List
                dataSource={conversations}
                renderItem={(c) => (
                  <List.Item
                    onClick={() => onSelect(c.id)}
                    style={{
                      padding: '10px 12px', cursor: 'pointer',
                      background: c.id === activeId ? '#e6f4ff' : '#fff',
                      borderBottom: '1px solid #f5f5f5'
                    }}
                  >
                    <List.Item.Meta
                      avatar={<Avatar src={c.otherAvatar || undefined}>{c.otherNickname?.[0] || '?'}</Avatar>}
                      title={
                        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 6 }}>
                          <Space size={4}>
                            <span>{c.otherNickname || `用户${c.otherUserId}`}</span>
                            <Tag style={{ margin: 0, fontSize: 10, lineHeight: '16px' }}>{ROLE_LABEL[c.otherRole] || c.otherRole}</Tag>
                          </Space>
                          <span style={{ fontSize: 11, color: '#999', fontWeight: 400 }}>{formatTime(c.lastMsgTime)}</span>
                        </div>
                      }
                      description={
                        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 6 }}>
                          <span style={{ fontSize: 12, color: '#888', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', maxWidth: 175 }}>
                            {c.lastMessage || '开始聊天吧'}
                          </span>
                          <Badge count={c.unreadCount || 0} size="small" />
                        </div>
                      }
                    />
                  </List.Item>
                )}
              />
            )}
          </Spin>
        </div>
      </div>

      {/* 右侧聊天窗口 */}
      <div style={{ flex: 1, display: 'flex', flexDirection: 'column', minWidth: 0 }}>
        {!active ? (
          <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Empty description="选择左侧会话开始沟通" />
          </div>
        ) : (
          <>
            <div style={{ padding: '10px 16px', borderBottom: '1px solid #f0f0f0', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
              <Space>
                <Avatar src={active.otherAvatar || undefined}>{active.otherNickname?.[0] || '?'}</Avatar>
                <div>
                  <div style={{ fontWeight: 600 }}>{active.otherNickname || `用户${active.otherUserId}`}</div>
                  <div style={{ fontSize: 12, color: '#999' }}>
                    {ROLE_LABEL[active.otherRole] || active.otherRole}
                    {active.houseId ? ` · 关联房源 #${active.houseId}` : ''}
                  </div>
                </div>
              </Space>
              <Popconfirm title="隐藏该会话（仅自己一侧，对方不受影响）？" onConfirm={() => onHide(active.id)} okText="隐藏" cancelText="取消">
                <Button type="text" size="small" icon={<DeleteOutlined />}>删除会话</Button>
              </Popconfirm>
            </div>

            {!connected && wasConnected && (
              <div style={{ padding: '6px 16px', background: '#fffbe6', borderBottom: '1px solid #ffe58f', fontSize: 12, color: '#ad6800' }}>
                实时连接中断，正在重连——仍可发送消息，对方接收可能延迟，恢复后将自动补齐。
              </div>
            )}

            <div style={{ flex: 1, overflowY: 'auto', padding: '14px 18px', background: '#fafafa' }}>
              {hasMore && (
                <div style={{ textAlign: 'center', marginBottom: 12 }}>
                  <Button size="small" loading={loadingMsg} onClick={() => loadMessages(active.id, pageNum + 1, true)}>加载更早消息</Button>
                </div>
              )}
              <Spin spinning={loadingMsg}>
                {messages.length === 0 ? <Empty description="暂无消息" image={Empty.PRESENTED_IMAGE_SIMPLE} /> : messages.map(renderBubble)}
              </Spin>
            </div>

            <div style={{ borderTop: '1px solid #f0f0f0', padding: 12 }}>
              <TextArea
                rows={2}
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onPressEnter={(e) => { if (!e.shiftKey) { e.preventDefault(); onSendText() } }}
                placeholder="输入消息，Enter 发送 / Shift+Enter 换行"
                maxLength={2000}
              />
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginTop: 8 }}>
                <Space>
                  <Upload accept="image/*" showUploadList={false} beforeUpload={onUploadImage}>
                    <Button icon={<PictureOutlined />}>图片</Button>
                  </Upload>
                  {hasPerm('chat:conversation:add') && (
                    <Button icon={<HomeOutlined />} onClick={() => setCardOpen(true)}>房源卡片</Button>
                  )}
                </Space>
                <Button type="primary" icon={<SendOutlined />} onClick={onSendText} disabled={!input.trim()}>发送</Button>
              </div>
            </div>
          </>
        )}
      </div>

      {/* 卖方房源卡片选择器（会员下方提示仅可发本会话关联房源） */}
      <Modal title="选择要推荐的房源" open={cardOpen} onCancel={() => setCardOpen(false)} onOk={onSendHouseCard} okText="发送卡片" destroyOnClose>
        {!hasPerm('chat:conversation:add') ? (
          <div style={{ color: '#888' }}>会员仅可发送本会话关联房源的卡片。</div>
        ) : sellerHouses.length === 0 ? (
          <Empty description="暂无已上架的自有房源" />
        ) : (
          <Select
            style={{ width: '100%' }}
            placeholder="选择自有已上架房源"
            value={selectedHouse ? `${selectedHouse.houseKind}:${selectedHouse.id}` : undefined}
            onChange={(val) => {
              const [houseKind, id] = val.split(':')
              setSelectedHouse(sellerHouses.find((h) => h.houseKind === houseKind && String(h.id) === id) || null)
            }}
            options={sellerHouses.map((h) => ({
              value: `${h.houseKind}:${h.id}`,
              label: `[${h.houseKind === 'lease' ? '租房' : '售房'}] ${h.address} · ¥${Number(h.price || 0).toLocaleString()}`
            }))}
          />
        )}
      </Modal>

      {/* 房源卡片详情：快照 vs 实时状态 */}
      <Modal title="房源卡片快照" open={!!cardDetail} onCancel={() => setCardDetail(null)} footer={null} destroyOnClose>
        {cardDetail && (
          <>
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="房源ID">{cardDetail.houseId}</Descriptions.Item>
              <Descriptions.Item label="类别">{cardDetail.houseKind === 'lease' ? '租房' : '售房'}</Descriptions.Item>
              <Descriptions.Item label="地址" span={2}>{cardDetail.address}</Descriptions.Item>
              <Descriptions.Item label="价格">¥{Number(cardDetail.price || 0).toLocaleString()}{cardDetail.houseKind === 'lease' ? '/月' : ''}</Descriptions.Item>
              <Descriptions.Item label="户型">{cardDetail.layout || '-'}</Descriptions.Item>
              <Descriptions.Item label="面积">{cardDetail.houseSize != null ? `${cardDetail.houseSize}㎡` : '-'}</Descriptions.Item>
              <Descriptions.Item label="发送时状态">{HOUSE_STATUS[cardDetail.status] || cardDetail.status}</Descriptions.Item>
            </Descriptions>
            {cardDetail.imageUrl && <Image src={cardDetail.imageUrl} width={200} style={{ marginTop: 12, borderRadius: 6 }} />}
            <div style={{ marginTop: 12 }}>
              <span style={{ color: '#666' }}>实时状态：</span>
              {liveStatus == null ? (
                <Tag>房源已删除或查询失败</Tag>
              ) : liveStatus.status === 1 ? (
                <Tag color="green">已上架（可咨询）</Tag>
              ) : (
                <Tag color="red">{HOUSE_STATUS[liveStatus.status] || '已下架'}，卡片为历史快照仅供参考</Tag>
              )}
            </div>
          </>
        )}
      </Modal>
    </div>
  )
}
