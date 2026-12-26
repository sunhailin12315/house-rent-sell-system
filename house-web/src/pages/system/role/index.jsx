import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Modal, message, Select,
  Popconfirm, Row, Col, Result, InputNumber, Tree, Drawer
} from 'antd'
import { PlusOutlined, SearchOutlined, ReloadOutlined, EditOutlined, DeleteOutlined, SafetyOutlined } from '@ant-design/icons'
import { roleApi, menuApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'
import { USER_STATUS } from '../../../utils/dict'

/**
 * 角色管理：CRUD + 菜单授权（Tree 勾选 → role/menus）。
 */
export default function RolePage() {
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

  const [grantOpen, setGrantOpen] = useState(false)
  const [grantTarget, setGrantTarget] = useState(null)
  const [treeData, setTreeData] = useState([])
  const [checkedKeys, setCheckedKeys] = useState([])
  const [grantLoading, setGrantLoading] = useState(false)

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await roleApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('system:role:list')) load(query)
  }, [query, load, hasPerm])

  if (!hasPerm('system:role:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问角色管理" />
  }

  const onSearch = (values) => setQuery({ ...values, pageNum: 1, pageSize: query.pageSize })
  const onReset = () => {
    searchForm.resetFields()
    setQuery({ pageNum: 1, pageSize: query.pageSize })
  }

  const openAdd = () => {
    setEditingId(null)
    editForm.resetFields()
    editForm.setFieldsValue({ status: 0, roleSort: 0 })
    setEditOpen(true)
  }

  const openEdit = (record) => {
    setEditingId(record.id)
    editForm.setFieldsValue({
      name: record.name,
      roleKey: record.roleKey,
      roleSort: record.roleSort,
      status: record.status ?? 0,
      description: record.description
    })
    setEditOpen(true)
  }

  const onSave = async () => {
    const values = await editForm.validateFields()
    setSaving(true)
    try {
      if (editingId) {
        await roleApi.edit({ id: editingId, ...values })
        message.success('修改成功')
      } else {
        await roleApi.add(values)
        message.success('新增成功')
      }
      setEditOpen(false)
      load(query)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (ids) => {
    await roleApi.remove(ids)
    message.success('删除成功')
    load(query)
  }

  // ---- 菜单授权 ----
  const toTree = (nodes) =>
    (nodes || []).map((n) => ({
      key: n.id,
      title: n.label,
      children: n.children ? toTree(n.children) : undefined
    }))

  const openGrant = async (record) => {
    setGrantTarget(record)
    setGrantLoading(true)
    setGrantOpen(true)
    try {
      const [treeRes, idsRes] = await Promise.all([menuApi.treeselect(), roleApi.menuIds(record.id)])
      setTreeData(toTree(treeRes.data || []))
      setCheckedKeys(idsRes.data || [])
    } finally {
      setGrantLoading(false)
    }
  }

  const onGrantSave = async () => {
    await roleApi.assignMenus({ roleId: grantTarget.id, menuIds: checkedKeys.map(Number) })
    message.success('授权成功，该角色用户下次登录后生效')
    setGrantOpen(false)
  }

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: '角色名称', dataIndex: 'name', width: 130 },
    { title: '角色标识', dataIndex: 'roleKey', width: 110, render: (v) => <Tag color={v === 'ADMIN' ? 'red' : v === 'AGENT' ? 'blue' : 'green'}>{v}</Tag> },
    { title: '排序', dataIndex: 'roleSort', width: 70 },
    { title: '状态', dataIndex: 'status', width: 90, render: (v) => { const t = USER_STATUS[v] || { text: v, color: 'default' }; return <Tag color={t.color}>{t.text}</Tag> } },
    { title: '描述', dataIndex: 'description', ellipsis: true },
    { title: '创建时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作', key: 'action', width: 230, fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          <PermButton perm="system:role:edit" type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>编辑</PermButton>
          <PermButton perm="system:role:edit" type="link" size="small" icon={<SafetyOutlined />} onClick={() => openGrant(record)}>分配权限</PermButton>
          {record.roleKey !== 'ADMIN' && (
            <Popconfirm title={`确定删除角色【${record.name}】？`} onConfirm={() => onDelete([record.id])} okText="删除" cancelText="取消">
              <PermButton perm="system:role:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
            </Popconfirm>
          )}
        </Space>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="name" label="角色名称">
            <Input placeholder="角色名称" allowClear style={{ width: 140 }} />
          </Form.Item>
          <Form.Item name="roleKey" label="标识符">
            <Input placeholder="roleKey" allowClear style={{ width: 140 }} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select placeholder="全部" allowClear style={{ width: 100 }}
              options={Object.entries(USER_STATUS).map(([k, v]) => ({ value: Number(k), label: v.text }))} />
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
          <PermButton perm="system:role:add" type="primary" icon={<PlusOutlined />} onClick={openAdd}>新增</PermButton>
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

      {/* 新增/编辑 */}
      <Modal
        title={editingId ? '编辑角色' : '新增角色'}
        open={editOpen}
        onOk={onSave}
        onCancel={() => setEditOpen(false)}
        confirmLoading={saving}
        destroyOnClose
      >
        <Form form={editForm} layout="vertical">
          <Form.Item name="name" label="角色名称" rules={[{ required: true, message: '请输入角色名称' }]}>
            <Input placeholder="如：经纪人" />
          </Form.Item>
          <Form.Item name="roleKey" label="角色标识" rules={[{ required: true, message: '请输入角色标识' }]}>
            <Input placeholder="如：AGENT（大写，唯一）" disabled={editingId !== null && editForm.getFieldValue('roleKey') === 'ADMIN'} />
          </Form.Item>
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="roleSort" label="显示顺序">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="status" label="状态">
                <Select options={[{ value: 0, label: '正常' }, { value: 1, label: '停用' }]} />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={2} placeholder="角色描述" />
          </Form.Item>
        </Form>
      </Modal>

      {/* 菜单授权 */}
      <Drawer
        title={`分配权限：${grantTarget?.name || ''}`}
        open={grantOpen}
        onClose={() => setGrantOpen(false)}
        width={420}
        extra={
          <Button type="primary" onClick={onGrantSave} loading={grantLoading}>
            保存授权
          </Button>
        }
      >
        {grantLoading ? (
          <div style={{ textAlign: 'center', padding: 40 }}>加载中...</div>
        ) : (
          <Tree
            checkable
            defaultExpandAll
            treeData={treeData}
            checkedKeys={checkedKeys}
            onCheck={(keys) => setCheckedKeys(keys)}
            style={{ maxHeight: '70vh', overflow: 'auto' }}
          />
        )}
      </Drawer>
    </div>
  )
}