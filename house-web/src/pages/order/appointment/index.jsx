import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Modal, message, Select,
  Popconfirm, DatePicker, Result, Radio
} from 'antd'
import {
  SearchOutlined, ReloadOutlined, DeleteOutlined, CheckOutlined, CloseOutlined, MessageOutlined
} from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { appointmentApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'
import { APPOINTMENT_STATUS, tagOf } from '../../../utils/dict'

const { RangePicker } = DatePicker

const KIND_TAG = {
  lease: { text: '租房', color: 'blue' },
  sell: { text: '售房', color: 'green' }
}

/**
 * 预约看房：会员在房源页发起预约；经纪人/管理员在此处理（确认/完成/取消）；
 * 数据范围后端控制（会员=本人 / 经纪人=跟进单 / 管理员=全部）。
 */
export default function AppointmentPage() {
  const { hasPerm, roles, user: me } = useAuth()
  const navigate = useNavigate()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()

  const [processOpen, setProcessOpen] = useState(false)
  const [processTarget, setProcessTarget] = useState(null)
  const [processForm] = Form.useForm()

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await appointmentApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('order:appointment:list')) load(query)
  }, [query, load, hasPerm])

  if (!hasPerm('order:appointment:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问预约看房" />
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

  const openProcess = (record) => {
    setProcessTarget(record)
    processForm.resetFields()
    // 待处理 → 可确认/取消；已确认 → 可完成/取消
    processForm.setFieldsValue({ status: record.status === 0 ? 1 : 2 })
    setProcessOpen(true)
  }

  const onProcess = async () => {
    const values = await processForm.validateFields()
    await appointmentApi.process({ id: processTarget.id, status: values.status })
    message.success('处理成功')
    setProcessOpen(false)
    load(query)
  }

  const onCancel = async (record) => {
    await appointmentApi.cancel(record.id)
    message.success('预约已取消')
    load(query)
  }

  const onDelete = async (ids) => {
    await appointmentApi.remove(ids)
    message.success('删除成功')
    load(query)
  }

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 60 },
    { title: '房源地址', dataIndex: 'houseAddress', width: 220, ellipsis: true },
    {
      title: '类别', dataIndex: 'houseKind', width: 80,
      render: (v) => { const t = KIND_TAG[v] || { text: v, color: 'default' }; return <Tag color={t.color}>{t.text}</Tag> }
    },
    { title: '房源ID', dataIndex: 'houseId', width: 80 },
    { title: '联系人', dataIndex: 'contactName', width: 100 },
    { title: '联系电话', dataIndex: 'contactMobile', width: 120 },
    { title: '预约时间', dataIndex: 'appointTime', width: 170 },
    {
      title: '状态', dataIndex: 'status', width: 90,
      render: (v) => { const t = tagOf(APPOINTMENT_STATUS, v); return <Tag color={t.color}>{t.text}</Tag> }
    },
    { title: '备注', dataIndex: 'remark', ellipsis: true },
    { title: '提交时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作', key: 'action', width: 200, fixed: 'right',
      render: (_, record) => {
        const mine = me && record.userId === me.id
        return (
          <Space size={2} wrap>
            {!mine && record.userId && hasPerm('chat:conversation:add') && !roles.includes('MEMBER') && (
              <Button type="link" size="small" icon={<MessageOutlined />}
                onClick={() => navigate(`/chat?target=${record.userId}`)}>联系会员</Button>
            )}
            {(record.status === 0 || record.status === 1) && (
              <PermButton perm="order:appointment:process" type="link" size="small" icon={<CheckOutlined />} onClick={() => openProcess(record)}>处理</PermButton>
            )}
            {(record.status === 0 || record.status === 1) && mine && (
              <Popconfirm title="确定取消该预约？" onConfirm={() => onCancel(record)} okText="取消预约" cancelText="再想想">
                <Button type="link" size="small" icon={<CloseOutlined />}>取消</Button>
              </Popconfirm>
            )}
            <Popconfirm title="确定删除该预约记录？" onConfirm={() => onDelete([record.id])} okText="删除" cancelText="取消">
              <PermButton perm="order:appointment:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
            </Popconfirm>
          </Space>
        )
      }
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="houseKind" label="类别">
            <Select placeholder="全部" allowClear style={{ width: 90 }}
              options={[{ value: 'lease', label: '租房' }, { value: 'sell', label: '售房' }]} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select placeholder="全部" allowClear style={{ width: 100 }}
              options={Object.entries(APPOINTMENT_STATUS).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
          </Form.Item>
          <Form.Item name="contactMobile" label="联系电话">
            <Input placeholder="电话" allowClear style={{ width: 130 }} />
          </Form.Item>
          <Form.Item name="range" label="预约时间">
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
        <div style={{ marginBottom: 12, color: '#999', fontSize: 12 }}>
          流程：会员在房源列表点「预约」发起 → 经纪人确认（状态变已确认，双方可见联系方式）→ 带看完成 → 标记已完成。
        </div>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
          scroll={{ x: 1450 }}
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

      {/* 处理弹窗 */}
      <Modal
        title={`处理预约：${processTarget?.houseAddress || ''}`}
        open={processOpen}
        onOk={onProcess}
        onCancel={() => setProcessOpen(false)}
        destroyOnClose
      >
        <Form form={processForm} layout="vertical">
          <Form.Item name="status" label="处理结果" rules={[{ required: true }]}>
            <Radio.Group>
              {processTarget?.status === 0 && (
                <>
                  <Radio value={1}>确认预约</Radio>
                  <Radio value={3}>取消预约</Radio>
                </>
              )}
              {processTarget?.status === 1 && (
                <>
                  <Radio value={2}>带看完成</Radio>
                  <Radio value={3}>取消预约</Radio>
                </>
              )}
            </Radio.Group>
          </Form.Item>
          <div style={{ color: '#999', fontSize: 12 }}>
            预约人：{processTarget?.contactName}（{processTarget?.contactMobile}），时间：{processTarget?.appointTime}
          </div>
        </Form>
      </Modal>
    </div>
  )
}