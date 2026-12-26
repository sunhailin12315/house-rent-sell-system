import { useCallback, useEffect, useState } from 'react'
import { Table, Card, Form, Input, Button, Space, Tag, Drawer, Empty, Spin, Descriptions } from 'antd'
import { SearchOutlined, ReloadOutlined, EyeOutlined, MessageOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { monitorApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'

const fmt = (v) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')

/**
 * 聊天监管（管理员只读）：全员会话分页表格 + 抽屉查看历史消息。
 * 后端仅提供只读接口，监管人员无法代发或撤回消息。
 */
export default function ChatMonitorPage() {
  const { hasPerm } = useAuth()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()

  const [drawerOpen, setDrawerOpen] = useState(false)
  const [target, setTarget] = useState(null)
  const [messages, setMessages] = useState([])
  const [msgTotal, setMsgTotal] = useState(0)
  const [msgQuery, setMsgQuery] = useState({ pageNum: 1, pageSize: 20 })
  const [msgLoading, setMsgLoading] = useState(false)

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await monitorApi.conversations(params)
      setData(res.data?.records || [])
      setTotal(res.data?.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('chat:monitor:list')) load(query)
  }, [query, load, hasPerm])

  const loadMessages = useCallback(async (conversationId, params) => {
    setMsgLoading(true)
    try {
      const res = await monitorApi.messages(conversationId, params)
      setMessages(res.data?.records || [])
      setMsgTotal(res.data?.total || 0)
    } finally {
      setMsgLoading(false)
    }
  }, [])

  const openDetail = (record) => {
    setTarget(record)
    setMsgQuery({ pageNum: 1, pageSize: 20 })
    loadMessages(record.id, { pageNum: 1, pageSize: 20 })
    setDrawerOpen(true)
  }

  const renderContent = (m) => {
    if (m.recallFlag === 1) return <span style={{ color: '#999', fontStyle: 'italic' }}>撤回了一条消息</span>
    if (m.msgType === 'image') return <Tag color="blue">[图片] {m.content}</Tag>
    if (m.msgType === 'house') {
      try {
        const card = JSON.parse(m.content)
        return <span>[房源卡片] {card.address} · ¥{Number(card.price || 0).toLocaleString()}</span>
      } catch (e) {
        return <span>[房源卡片]</span>
      }
    }
    return m.content
  }

  if (!hasPerm('chat:monitor:list')) {
    return <Empty description="没有权限访问聊天监管" />
  }

  const columns = [
    { title: '会话ID', dataIndex: 'id', width: 80 },
    { title: '用户一', dataIndex: 'firstNickname', width: 130, render: (v, r) => `${v || ''} (#${r.firstUserId})` },
    { title: '用户二', dataIndex: 'secondNickname', width: 130, render: (v, r) => `${v || ''} (#${r.secondUserId})` },
    {
      title: '关联房源', key: 'house', width: 160,
      render: (_, r) => (r.houseId ? `${r.houseKind === 'lease' ? '租房' : '售房'} #${r.houseId}` : '-')
    },
    { title: '消息数', dataIndex: 'messageCount', width: 80 },
    { title: '最后消息', dataIndex: 'lastMessage', ellipsis: true },
    { title: '最后消息时间', dataIndex: 'lastMsgTime', width: 170, render: fmt },
    {
      title: '操作', key: 'action', width: 100, fixed: 'right',
      render: (_, record) => (
        <Button type="link" size="small" icon={<EyeOutlined />} onClick={() => openDetail(record)}>查看</Button>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={(v) => setQuery({ ...v, pageNum: 1, pageSize: query.pageSize })}>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>搜索</Button>
              <Button icon={<ReloadOutlined />} onClick={() => {
                searchForm.resetFields()
                setQuery({ pageNum: 1, pageSize: query.pageSize })
              }}>重置</Button>
            </Space>
          </Form.Item>
        </Form>
      </Card>
      <Card size="small">
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
          scroll={{ x: 1100 }}
          pagination={{
            current: query.pageNum,
            pageSize: query.pageSize,
            total,
            showSizeChanger: true,
            showTotal: (t) => `共 ${t} 个会话`,
            onChange: (pageNum, pageSize) => setQuery((prev) => ({ ...prev, pageNum, pageSize }))
          }}
        />
      </Card>

      <Drawer
        title={`会话 #${target?.id ?? ''} 消息记录（只读）`}
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        width={680}
      >
        {target && (
          <>
            <Descriptions size="small" bordered column={2} style={{ marginBottom: 16 }}>
              <Descriptions.Item label="用户一">{target.firstNickname} (#{target.firstUserId})</Descriptions.Item>
              <Descriptions.Item label="用户二">{target.secondNickname} (#{target.secondUserId})</Descriptions.Item>
              <Descriptions.Item label="关联房源" span={2}>
                {target.houseId ? `${target.houseKind === 'lease' ? '租房' : '售房'} #${target.houseId}` : '-'}
              </Descriptions.Item>
            </Descriptions>
            <Spin spinning={msgLoading}>
              {messages.length === 0 ? (
                <Empty description="暂无消息" />
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {messages.map((m) => (
                    <div key={m.id} style={{ padding: 10, background: '#fafafa', borderRadius: 6 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: '#888' }}>
                        <span><MessageOutlined /> {m.senderNickname || `用户#${m.senderId}`} ({m.msgType})</span>
                        <span>{fmt(m.createTime)}</span>
                      </div>
                      <div style={{ marginTop: 6, wordBreak: 'break-word' }}>{renderContent(m)}</div>
                    </div>
                  ))}
                </div>
              )}
            </Spin>
            <div style={{ textAlign: 'right', marginTop: 16 }}>
              <Space>
                <Button size="small" disabled={msgQuery.pageNum <= 1} onClick={() => {
                  const next = { ...msgQuery, pageNum: msgQuery.pageNum - 1 }
                  setMsgQuery(next)
                  loadMessages(target.id, next)
                }}>上一页</Button>
                <span style={{ fontSize: 12, color: '#888' }}>
                  第 {msgQuery.pageNum} 页 / 共 {Math.max(1, Math.ceil(msgTotal / msgQuery.pageSize))} 页
                </span>
                <Button size="small" disabled={msgQuery.pageNum * msgQuery.pageSize >= msgTotal} onClick={() => {
                  const next = { ...msgQuery, pageNum: msgQuery.pageNum + 1 }
                  setMsgQuery(next)
                  loadMessages(target.id, next)
                }}>下一页</Button>
              </Space>
            </div>
          </>
        )}
      </Drawer>
    </div>
  )
}
