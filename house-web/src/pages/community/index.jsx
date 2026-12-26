import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Modal, message,
  Popconfirm, Row, Col, Result, InputNumber
} from 'antd'
import { PlusOutlined, SearchOutlined, ReloadOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons'
import { communityApi } from '../../api'
import { useAuth } from '../../context/AuthContext'
import PermButton from '../../components/PermButton'

/**
 * 小区管理：CRUD。删除保护由后端校验（存在楼栋/房源时拒绝）。
 */
export default function CommunityPage() {
  const { hasPerm } = useAuth()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()

  const [editOpen, setEditOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [editForm] = Form.useForm()
  const [saving, setSaving] = useState(false)

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await communityApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('community:community:list')) load(query)
  }, [query, load, hasPerm])

  if (!hasPerm('community:community:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问小区管理" />
  }

  const onSearch = (values) => setQuery({ ...values, pageNum: 1, pageSize: query.pageSize })
  const onReset = () => {
    searchForm.resetFields()
    setQuery({ pageNum: 1, pageSize: query.pageSize })
  }

  const openAdd = () => {
    setEditingId(null)
    editForm.resetFields()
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
        await communityApi.edit({ id: editingId, ...values })
        message.success('修改成功')
      } else {
        await communityApi.add(values)
        message.success('新增成功')
      }
      setEditOpen(false)
      load(query)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (ids) => {
    await communityApi.remove(ids)
    message.success('删除成功')
    load(query)
  }

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: '小区名称', dataIndex: 'name', width: 150 },
    { title: '区域', dataIndex: 'region', width: 100 },
    { title: '地址', dataIndex: 'address', ellipsis: true },
    { title: '物业公司', dataIndex: 'propertyCompany', width: 120, ellipsis: true },
    { title: '物业电话', dataIndex: 'pmContact', width: 130 },
    { title: '楼栋数', dataIndex: 'totalBuildings', width: 80 },
    { title: '总户数', dataIndex: 'totalHouseholds', width: 80 },
    { title: '建成年份', dataIndex: 'buildYear', width: 90 },
    {
      title: '操作', key: 'action', width: 130, fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          <PermButton perm="community:community:edit" type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>编辑</PermButton>
          <Popconfirm title={`确定删除小区【${record.name}】？`} onConfirm={() => onDelete([record.id])} okText="删除" cancelText="取消">
            <PermButton perm="community:community:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="name" label="小区名称">
            <Input placeholder="小区名称" allowClear style={{ width: 150 }} />
          </Form.Item>
          <Form.Item name="region" label="区域">
            <Input placeholder="如：浑南区" allowClear style={{ width: 130 }} />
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
          <PermButton perm="community:community:add" type="primary" icon={<PlusOutlined />} onClick={openAdd}>新增</PermButton>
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

      <Modal
        title={editingId ? '编辑小区' : '新增小区'}
        open={editOpen}
        onOk={onSave}
        onCancel={() => setEditOpen(false)}
        confirmLoading={saving}
        destroyOnClose
        width={720}
      >
        <Form form={editForm} layout="vertical">
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="name" label="小区名称" rules={[{ required: true, message: '请输入小区名称' }]}>
                <Input placeholder="小区名称" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="region" label="所属区域">
                <Input placeholder="如：浑南区" />
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="address" label="小区地址">
                <Input placeholder="小区地址" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="longitude" label="经度">
                <InputNumber step={0.000001} style={{ width: '100%' }} placeholder="123.456789" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="latitude" label="纬度">
                <InputNumber step={0.000001} style={{ width: '100%' }} placeholder="41.765432" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="totalBuildings" label="楼栋总数">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="totalHouseholds" label="总户数">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="propertyCompany" label="物业公司">
                <Input placeholder="物业公司" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="pmContact" label="物业联系方式">
                <Input placeholder="电话" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="buildYear" label="建成年份">
                <InputNumber min={1900} max={2100} style={{ width: '100%' }} placeholder="如 2015" />
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="facility" label="配套设施">
                <Input placeholder="如：近地铁/幼儿园/商超" />
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="description" label="小区简介">
                <Input.TextArea rows={3} />
              </Form.Item>
            </Col>
          </Row>
        </Form>
      </Modal>
    </div>
  )
}