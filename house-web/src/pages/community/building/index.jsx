import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Modal, message, Select,
  Popconfirm, Row, Col, Result, InputNumber
} from 'antd'
import { PlusOutlined, SearchOutlined, ReloadOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons'
import { buildingApi, communityApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'

/**
 * 楼栋管理：CRUD，按小区筛选/级联。
 */
export default function BuildingPage() {
  const { hasPerm } = useAuth()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()
  const [communities, setCommunities] = useState([])

  const [editOpen, setEditOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [editForm] = Form.useForm()
  const [saving, setSaving] = useState(false)

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await buildingApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('community:building:list')) load(query)
    communityApi.all().then((res) => setCommunities(res.data || [])).catch(() => {})
  }, [query, load, hasPerm])

  if (!hasPerm('community:building:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问楼栋管理" />
  }

  const communityOptions = communities.map((c) => ({ value: c.id, label: c.name }))

  const onSearch = (values) => setQuery({ ...values, pageNum: 1, pageSize: query.pageSize })
  const onReset = () => {
    searchForm.resetFields()
    setQuery({ pageNum: 1, pageSize: query.pageSize })
  }

  const openAdd = () => {
    setEditingId(null)
    editForm.resetFields()
    editForm.setFieldsValue({ unitCount: 1, floorCount: 0, totalHouseholds: 0 })
    setEditOpen(true)
  }

  const openEdit = (record) => {
    setEditingId(record.id)
    editForm.setFieldsValue(record)
    setEditOpen(true)
  }

  const onSave = async () => {
    const values = await editForm.validateFields()
    setSaving(true)
    try {
      if (editingId) {
        await buildingApi.edit({ id: editingId, ...values })
        message.success('修改成功')
      } else {
        await buildingApi.add(values)
        message.success('新增成功')
      }
      setEditOpen(false)
      load(query)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (ids) => {
    await buildingApi.remove(ids)
    message.success('删除成功')
    load(query)
  }

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: '所属小区', dataIndex: 'communityName', width: 150 },
    { title: '楼栋号', dataIndex: 'buildingNo', width: 100 },
    { title: '单元数', dataIndex: 'unitCount', width: 80 },
    { title: '楼层数', dataIndex: 'floorCount', width: 80 },
    { title: '总户数', dataIndex: 'totalHouseholds', width: 80 },
    { title: '备注', dataIndex: 'description', ellipsis: true },
    { title: '创建时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作', key: 'action', width: 130, fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          <PermButton perm="community:building:edit" type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>编辑</PermButton>
          <Popconfirm title={`确定删除楼栋【${record.buildingNo}】？`} onConfirm={() => onDelete([record.id])} okText="删除" cancelText="取消">
            <PermButton perm="community:building:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="communityId" label="小区">
            <Select placeholder="全部小区" allowClear style={{ width: 170 }} options={communityOptions} showSearch optionFilterProp="label" />
          </Form.Item>
          <Form.Item name="buildingNo" label="楼栋号">
            <Input placeholder="如：1栋" allowClear style={{ width: 120 }} />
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
          <PermButton perm="community:building:add" type="primary" icon={<PlusOutlined />} onClick={openAdd}>新增</PermButton>
        </Space>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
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

      <Modal
        title={editingId ? '编辑楼栋' : '新增楼栋'}
        open={editOpen}
        onOk={onSave}
        onCancel={() => setEditOpen(false)}
        confirmLoading={saving}
        destroyOnClose
        width={600}
      >
        <Form form={editForm} layout="vertical">
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="communityId" label="所属小区" rules={[{ required: true, message: '请选择小区' }]}>
                <Select placeholder="选择小区" options={communityOptions} showSearch optionFilterProp="label" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="buildingNo" label="楼栋号" rules={[{ required: true, message: '请输入楼栋号' }]}>
                <Input placeholder="如：1栋" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="unitCount" label="单元数">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="floorCount" label="楼层数">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="totalHouseholds" label="总户数">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="description" label="备注">
                <Input.TextArea rows={2} placeholder="如：高层住宅，两梯四户" />
              </Form.Item>
            </Col>
          </Row>
        </Form>
      </Modal>
    </div>
  )
}