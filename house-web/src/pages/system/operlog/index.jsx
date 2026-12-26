import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Drawer, Descriptions, message,
  Select, Popconfirm, DatePicker, Result
} from 'antd'
import { SearchOutlined, ReloadOutlined, DeleteOutlined, DownloadOutlined, EyeOutlined } from '@ant-design/icons'
import { logApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'
import { BUSINESS_TYPE } from '../../../utils/dict'

const { RangePicker } = DatePicker

/**
 * 操作日志：分页查询（标题/类型/操作人/状态/时间范围）、行详情、删除、导出。
 */
export default function OperlogPage() {
  const { hasPerm } = useAuth()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()
  const [detail, setDetail] = useState(null)
  const [selectedIds, setSelectedIds] = useState([])

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await logApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('system:operlog:list')) load(query)
  }, [query, load, hasPerm])

  if (!hasPerm('system:operlog:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问操作日志" />
  }

  const onSearch = (values) => {
    const { range, ...rest } = values
    const params = { ...rest, pageNum: 1, pageSize: query.pageSize }
    if (range && range.length === 2) {
      params.beginTime = range[0].format('YYYY-MM-DD HH:mm:ss')
      params.endTime = range[1].format('YYYY-MM-DD HH:mm:ss')
    }
    setQuery(params)
  }

  const onReset = () => {
    searchForm.resetFields()
    setQuery({ pageNum: 1, pageSize: query.pageSize })
  }

  const onDelete = async (ids) => {
    await logApi.remove(ids)
    message.success('删除成功')
    setSelectedIds([])
    load(query)
  }

  const columns = [
    { title: '日志ID', dataIndex: 'operId', width: 80 },
    { title: '模块', dataIndex: 'title', width: 110 },
    {
      title: '类型', dataIndex: 'businessType', width: 90,
      render: (v) => <Tag color="geekblue">{BUSINESS_TYPE[v] || v || '-'}</Tag>
    },
    { title: '操作人', dataIndex: 'operName', width: 100 },
    { title: '方式', dataIndex: 'requestMethod', width: 70 },
    { title: 'URL', dataIndex: 'operUrl', width: 200, ellipsis: true },
    { title: 'IP', dataIndex: 'operIp', width: 120, ellipsis: true },
    {
      title: '状态', dataIndex: 'status', width: 80,
      render: (v) => <Tag color={v === 0 ? 'success' : 'error'}>{v === 0 ? '正常' : '异常'}</Tag>
    },
    { title: '耗时(ms)', dataIndex: 'costTime', width: 90 },
    { title: '操作时间', dataIndex: 'operTime', width: 170 },
    {
      title: '操作', key: 'action', width: 130, fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          <Button type="link" size="small" icon={<EyeOutlined />} onClick={() => setDetail(record)}>详情</Button>
          <Popconfirm title="确定删除该日志？" onConfirm={() => onDelete([record.operId])} okText="删除" cancelText="取消">
            <PermButton perm="system:operlog:remove" type="link" size="small" danger>删除</PermButton>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="title" label="模块标题">
            <Input placeholder="如：用户管理" allowClear style={{ width: 130 }} />
          </Form.Item>
          <Form.Item name="businessType" label="业务类型">
            <Select placeholder="全部" allowClear style={{ width: 120 }}
              options={Object.entries(BUSINESS_TYPE).map(([k, v]) => ({ value: k, label: v }))} />
          </Form.Item>
          <Form.Item name="operName" label="操作人">
            <Input placeholder="操作人" allowClear style={{ width: 110 }} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select placeholder="全部" allowClear style={{ width: 90 }}
              options={[{ value: 0, label: '正常' }, { value: 1, label: '异常' }]} />
          </Form.Item>
          <Form.Item name="range" label="时间">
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
          <PermButton perm="system:operlog:export" icon={<DownloadOutlined />} onClick={() => {
            const { pageNum, pageSize, range, ...rest } = searchForm.getFieldsValue()
            const params = { ...rest }
            if (range && range.length === 2) {
              params.beginTime = range[0].format('YYYY-MM-DD HH:mm:ss')
              params.endTime = range[1].format('YYYY-MM-DD HH:mm:ss')
            }
            logApi.exportExcel(params)
          }}>导出</PermButton>
          <Popconfirm
            title={`确定删除选中的 ${selectedIds.length} 条日志？`}
            onConfirm={() => onDelete(selectedIds)}
            okText="删除" cancelText="取消"
            disabled={selectedIds.length === 0}
          >
            <PermButton perm="system:operlog:remove" danger disabled={selectedIds.length === 0} icon={<DeleteOutlined />}>
              批量删除
            </PermButton>
          </Popconfirm>
        </Space>
        <Table
          rowKey="operId"
          columns={columns}
          dataSource={data}
          loading={loading}
          scroll={{ x: 1400 }}
          rowSelection={{
            selectedRowKeys: selectedIds,
            onChange: (keys) => setSelectedIds(keys)
          }}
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

      {/* 详情抽屉 */}
      <Drawer title={`日志详情 #${detail?.operId ?? ''}`} open={!!detail} onClose={() => setDetail(null)} width={640}>
        {detail && (
          <>
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="模块">{detail.title}</Descriptions.Item>
              <Descriptions.Item label="业务类型">{BUSINESS_TYPE[detail.businessType] || detail.businessType}</Descriptions.Item>
              <Descriptions.Item label="操作人">{detail.operName}</Descriptions.Item>
              <Descriptions.Item label="状态">
                <Tag color={detail.status === 0 ? 'success' : 'error'}>{detail.status === 0 ? '正常' : '异常'}</Tag>
              </Descriptions.Item>
              <Descriptions.Item label="请求方式">{detail.requestMethod}</Descriptions.Item>
              <Descriptions.Item label="耗时">{detail.costTime} ms</Descriptions.Item>
              <Descriptions.Item label="IP" span={2}>{detail.operIp}</Descriptions.Item>
              <Descriptions.Item label="URL" span={2}>{detail.operUrl}</Descriptions.Item>
              <Descriptions.Item label="方法" span={2}>{detail.method}</Descriptions.Item>
              <Descriptions.Item label="操作时间" span={2}>{detail.operTime}</Descriptions.Item>
            </Descriptions>
            <h4>请求参数</h4>
            <pre style={{ background: '#f5f5f5', padding: 12, borderRadius: 6, maxHeight: 200, overflow: 'auto', whiteSpace: 'pre-wrap' }}>
              {detail.operParam || '（无）'}
            </pre>
            <h4>返回结果</h4>
            <pre style={{ background: '#f5f5f5', padding: 12, borderRadius: 6, maxHeight: 200, overflow: 'auto', whiteSpace: 'pre-wrap' }}>
              {detail.jsonResult || '（无）'}
            </pre>
            {detail.errorMsg && (
              <>
                <h4 style={{ color: '#cf1322' }}>异常信息</h4>
                <pre style={{ background: '#fff2f0', padding: 12, borderRadius: 6, maxHeight: 200, overflow: 'auto', whiteSpace: 'pre-wrap' }}>
                  {detail.errorMsg}
                </pre>
              </>
            )}
          </>
        )}
      </Drawer>
    </div>
  )
}