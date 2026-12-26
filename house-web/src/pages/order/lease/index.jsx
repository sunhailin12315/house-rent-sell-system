import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Modal, message, Select,
  Popconfirm, Drawer, Descriptions, Result, DatePicker, Radio
} from 'antd'
import {
  SearchOutlined, ReloadOutlined, DownloadOutlined, EyeOutlined,
  CheckOutlined, CloseOutlined, WalletOutlined, StopOutlined, FlagOutlined, DeleteOutlined,
  MessageOutlined
} from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { leaseOrderApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'
import { ORDER_STATUS, PAY_STATUS, tagOf } from '../../../utils/dict'

const { RangePicker } = DatePicker

/**
 * 租房订单：数据范围由后端控制（会员=本人 / 经纪人=名下房源 / 管理员=全部）。
 * 操作按状态机呈现：0审核 → 1支付 → 3完成；0/1可取消；0/2/5可删除。
 */
export default function LeaseOrderPage() {
  const { hasPerm, roles, user: me } = useAuth()
  const navigate = useNavigate()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()

  const [detail, setDetail] = useState(null)
  const [auditOpen, setAuditOpen] = useState(false)
  const [auditTarget, setAuditTarget] = useState(null)
  const [auditForm] = Form.useForm()

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await leaseOrderApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('order:lease:list')) load(query)
  }, [query, load, hasPerm])

  if (!hasPerm('order:lease:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问租房订单" />
  }

  const buildParams = (values) => {
    const { range, ...rest } = values
    const params = { ...rest, pageNum: 1, pageSize: query.pageSize }
    if (range && range.length === 2) {
      params.beginTime = range[0].format('YYYY-MM-DD HH:mm:ss')
      params.endTime = range[1].format('YYYY-MM-DD HH:mm:ss')
    }
    return params
  }

  const onSearch = (values) => setQuery(buildParams(values))
  const onReset = () => {
    searchForm.resetFields()
    setQuery({ pageNum: 1, pageSize: query.pageSize })
  }

  const openDetail = async (record) => {
    const res = await leaseOrderApi.get(record.id)
    setDetail(res.data)
  }

  const openAudit = (record) => {
    setAuditTarget(record)
    auditForm.resetFields()
    auditForm.setFieldsValue({ pass: true })
    setAuditOpen(true)
  }

  const onAudit = async () => {
    const values = await auditForm.validateFields()
    await leaseOrderApi.audit({ id: auditTarget.id, pass: values.pass, auditRemark: values.auditRemark })
    message.success(values.pass ? '审核通过，买家可支付' : '已拒绝该订单')
    setAuditOpen(false)
    load(query)
  }

  const onPay = async (record) => {
    await leaseOrderApi.pay(record.id)
    message.success(`支付成功（模拟渠道，金额 ¥${Number(record.userMoney || 0).toLocaleString()}），房源已标记为已租`)
    load(query)
  }

  const onCancel = async (record) => {
    await leaseOrderApi.cancel(record.id)
    message.success('订单已取消')
    load(query)
  }

  const onComplete = async (record) => {
    await leaseOrderApi.complete(record.id)
    message.success('订单已完成')
    load(query)
  }

  const onDelete = async (ids) => {
    await leaseOrderApi.remove(ids)
    message.success('删除成功')
    load(query)
  }

  const columns = [
    { title: '订单号', dataIndex: 'orderNo', width: 190 },
    { title: '房产地址', dataIndex: 'address', width: 200, ellipsis: true },
    { title: '户型', dataIndex: 'layout', width: 100 },
    {
      title: '月租', dataIndex: 'houseMoney', width: 100,
      render: (v) => (v != null ? Number(v).toLocaleString() : '-')
    },
    { title: '租客', dataIndex: 'userName', width: 90 },
    { title: '电话', dataIndex: 'userMobile', width: 120 },
    {
      title: '租期', key: 'lease', width: 180,
      render: (_, r) => (r.leaseStart ? `${r.leaseStart} ~ ${r.leaseEnd || '?'}` : '-')
    },
    {
      title: '实付', dataIndex: 'userMoney', width: 100,
      render: (v) => (v != null ? <b style={{ color: '#cf1322' }}>{Number(v).toLocaleString()}</b> : '-')
    },
    {
      title: '订单状态', dataIndex: 'status', width: 130,
      render: (v) => { const t = tagOf(ORDER_STATUS, v); return <Tag color={t.color}>{t.text}</Tag> }
    },
    {
      title: '支付', dataIndex: 'payStatus', width: 80,
      render: (v) => { const t = tagOf(PAY_STATUS, v); return <Tag color={t.color}>{t.text}</Tag> }
    },
    { title: '下单时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作', key: 'action', width: 250, fixed: 'right',
      render: (_, record) => {
        const mine = me && record.userId === me.id
        return (
          <Space size={2} wrap>
            <Button type="link" size="small" icon={<EyeOutlined />} onClick={() => openDetail(record)}>详情</Button>
            {!mine && record.userId && hasPerm('chat:conversation:add') && !roles.includes('MEMBER') && (
              <Button type="link" size="small" icon={<MessageOutlined />}
                onClick={() => navigate(`/chat?target=${record.userId}`)}>联系会员</Button>
            )}
            {record.status === 0 && (
              <PermButton perm="order:lease:audit" type="link" size="small" icon={<CheckOutlined />} onClick={() => openAudit(record)}>审核</PermButton>
            )}
            {record.status === 1 && mine && hasPerm('order:lease:pay') && (
              <Popconfirm
                title={`模拟支付 ¥${Number(record.userMoney || 0).toLocaleString()}？`}
                onConfirm={() => onPay(record)} okText="确认支付" cancelText="取消"
              >
                <PermButton perm="order:lease:pay" type="link" size="small" icon={<WalletOutlined />}>支付</PermButton>
              </Popconfirm>
            )}
            {(record.status === 0 || record.status === 1) && mine && (
              <Popconfirm title="确定取消该订单？" onConfirm={() => onCancel(record)} okText="取消订单" cancelText="再想想">
                <Button type="link" size="small" icon={<StopOutlined />}>取消</Button>
              </Popconfirm>
            )}
            {record.status === 3 && (
              <Popconfirm title="确认该订单已完成（租约结束）？" onConfirm={() => onComplete(record)} okText="完成" cancelText="取消">
                <PermButton perm="order:lease:audit" type="link" size="small" icon={<FlagOutlined />}>完成</PermButton>
              </Popconfirm>
            )}
            {(record.status === 0 || record.status === 2 || record.status === 5) && (
              <Popconfirm title="确定删除该订单？" onConfirm={() => onDelete([record.id])} okText="删除" cancelText="取消">
                <PermButton perm="order:lease:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
              </Popconfirm>
            )}
          </Space>
        )
      }
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="orderNo" label="订单号">
            <Input placeholder="订单号" allowClear style={{ width: 180 }} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select placeholder="全部" allowClear style={{ width: 140 }}
              options={Object.entries(ORDER_STATUS).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
          </Form.Item>
          <Form.Item name="userName" label="租客">
            <Input placeholder="租客姓名" allowClear style={{ width: 110 }} />
          </Form.Item>
          <Form.Item name="range" label="下单时间">
            <RangePicker showTime style={{ width: 340 }} />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>搜索</Button>
              <Button icon={<ReloadOutlined />} onClick={onReset}>重置</Button>
            </Space>
          </Form.Item>
        </Form>
      </Card>

      <Card size="small">
        <Space style={{ marginBottom: 12 }}>
          <PermButton perm="order:lease:export" icon={<DownloadOutlined />} onClick={() => {
            const { pageNum, pageSize, range, ...rest } = searchForm.getFieldsValue()
            const params = { ...rest }
            if (range && range.length === 2) {
              params.beginTime = range[0].format('YYYY-MM-DD HH:mm:ss')
              params.endTime = range[1].format('YYYY-MM-DD HH:mm:ss')
            }
            leaseOrderApi.exportExcel(params)
          }}>导出</PermButton>
          <span style={{ color: '#999', fontSize: 12 }}>提示：会员在「租房房源」页下单；状态流转 待审核→待支付→已支付→已完成</span>
        </Space>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
          scroll={{ x: 1700 }}
          pagination={{
            current: query.pageNum,
            pageSize: query.pageSize,
            total,
            showSizeChanger: true,
            showTotal: (t) => `共 ${t} 条`,
            onChange: (pageNum, pageSize) => setQuery((prev) => ({ ...prev, pageNum, pageSize }))
          }}
        />
      </Card>

      {/* 审核弹窗 */}
      <Modal
        title={`订单审核：${auditTarget?.orderNo || ''}`}
        open={auditOpen}
        onOk={onAudit}
        onCancel={() => setAuditOpen(false)}
        destroyOnClose
      >
        <Form form={auditForm} layout="vertical">
          <Form.Item name="pass" label="审核结果" rules={[{ required: true }]}>
            <Radio.Group>
              <Radio value={true}>通过（买家可支付）</Radio>
              <Radio value={false}>拒绝</Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item name="auditRemark" label="审核意见">
            <Input.TextArea rows={2} placeholder="如：信息属实，同意出租 / 联系方式有误" />
          </Form.Item>
          <div style={{ color: '#999', fontSize: 12 }}>
            房源：{auditTarget?.address}（月租 ¥{auditTarget?.houseMoney != null ? Number(auditTarget.houseMoney).toLocaleString() : '-'}）
          </div>
        </Form>
      </Modal>

      {/* 详情抽屉 */}
      <Drawer title={`订单详情：${detail?.orderNo ?? ''}`} open={!!detail} onClose={() => setDetail(null)} width={620}>
        {detail && (
          <Descriptions bordered size="small" column={2}>
            <Descriptions.Item label="订单状态">
              <Tag color={tagOf(ORDER_STATUS, detail.status).color}>{tagOf(ORDER_STATUS, detail.status).text}</Tag>
            </Descriptions.Item>
            <Descriptions.Item label="支付状态">
              <Tag color={tagOf(PAY_STATUS, detail.payStatus).color}>{tagOf(PAY_STATUS, detail.payStatus).text}</Tag>
            </Descriptions.Item>
            <Descriptions.Item label="房产地址" span={2}>{detail.address}</Descriptions.Item>
            <Descriptions.Item label="户型">{detail.layout || '-'}</Descriptions.Item>
            <Descriptions.Item label="房产类型">{detail.houseType || '-'}</Descriptions.Item>
            <Descriptions.Item label="月租（快照）">{detail.houseMoney != null ? `${Number(detail.houseMoney).toLocaleString()} 元` : '-'}</Descriptions.Item>
            <Descriptions.Item label="面积（快照）">{detail.houseSize != null ? `${detail.houseSize} ㎡` : '-'}</Descriptions.Item>
            <Descriptions.Item label="租客">{detail.userName}</Descriptions.Item>
            <Descriptions.Item label="租客电话">{detail.userMobile}</Descriptions.Item>
            <Descriptions.Item label="租期">{detail.leaseStart ? `${detail.leaseStart} ~ ${detail.leaseEnd || '?'}` : '-'}</Descriptions.Item>
            <Descriptions.Item label="实付金额">
              {detail.userMoney != null ? <b style={{ color: '#cf1322' }}>{Number(detail.userMoney).toLocaleString()} 元</b> : '-'}
            </Descriptions.Item>
            <Descriptions.Item label="租客备注" span={2}>{detail.userRemark || '-'}</Descriptions.Item>
            <Descriptions.Item label="审核意见" span={2}>{detail.auditRemark || '-'}</Descriptions.Item>
            <Descriptions.Item label="支付时间">{detail.payTime || '-'}</Descriptions.Item>
            <Descriptions.Item label="下单时间">{detail.createTime || '-'}</Descriptions.Item>
          </Descriptions>
        )}
      </Drawer>
    </div>
  )
}