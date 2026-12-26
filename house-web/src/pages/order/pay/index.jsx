import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Select, DatePicker, Result
} from 'antd'
import { SearchOutlined, ReloadOutlined, DownloadOutlined } from '@ant-design/icons'
import { payApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'

const { RangePicker } = DatePicker

const KIND_TAG = {
  lease: { text: '租房', color: 'blue' },
  sell: { text: '售房', color: 'green' }
}
const PAY_RECORD_STATUS = {
  0: { text: '处理中', color: 'processing' },
  1: { text: '成功', color: 'success' },
  2: { text: '失败', color: 'error' }
}

/**
 * 支付记录：只读列表 + 导出（流水由订单支付流程自动写入，模拟渠道 MOCK）。
 */
export default function PayPage() {
  const { hasPerm } = useAuth()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await payApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('order:pay:list')) load(query)
  }, [query, load, hasPerm])

  if (!hasPerm('order:pay:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问支付记录" />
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

  const columns = [
    { title: '流水ID', dataIndex: 'id', width: 80 },
    { title: '订单号', dataIndex: 'orderNo', width: 190 },
    {
      title: '类别', dataIndex: 'orderKind', width: 80,
      render: (v) => { const t = KIND_TAG[v] || { text: v, color: 'default' }; return <Tag color={t.color}>{t.text}</Tag> }
    },
    {
      title: '金额', dataIndex: 'amount', width: 130,
      render: (v) => <b style={{ color: '#cf1322' }}>{Number(v).toLocaleString()} 元</b>
    },
    { title: '渠道', dataIndex: 'channel', width: 90, render: (v) => <Tag>{v}</Tag> },
    { title: '交易号', dataIndex: 'tradeNo', width: 240, ellipsis: true },
    {
      title: '状态', dataIndex: 'status', width: 90,
      render: (v) => { const t = PAY_RECORD_STATUS[v] || { text: v, color: 'default' }; return <Tag color={t.color}>{t.text}</Tag> }
    },
    { title: '支付时间', dataIndex: 'payTime', width: 170 },
    { title: '创建时间', dataIndex: 'createTime', width: 170 }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="orderNo" label="订单号">
            <Input placeholder="订单号" allowClear style={{ width: 180 }} />
          </Form.Item>
          <Form.Item name="orderKind" label="类别">
            <Select placeholder="全部" allowClear style={{ width: 90 }}
              options={[{ value: 'lease', label: '租房' }, { value: 'sell', label: '售房' }]} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select placeholder="全部" allowClear style={{ width: 100 }}
              options={Object.entries(PAY_RECORD_STATUS).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
          </Form.Item>
          <Form.Item name="range" label="支付时间">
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
          <PermButton perm="order:pay:export" icon={<DownloadOutlined />} onClick={() => {
            const { pageNum, pageSize, range, ...rest } = searchForm.getFieldsValue()
            const params = { ...rest }
            if (range && range.length === 2) {
              params.beginTime = range[0].format('YYYY-MM-DD HH:mm:ss')
              params.endTime = range[1].format('YYYY-MM-DD HH:mm:ss')
            }
            payApi.exportExcel(params)
          }}>导出</PermButton>
          <span style={{ color: '#999', fontSize: 12 }}>当前为模拟支付（MOCK 渠道），流水支持对账追溯；预留 ALIPAY/WECHAT 扩展位</span>
        </Space>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
          scroll={{ x: 1200 }}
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
    </div>
  )
}