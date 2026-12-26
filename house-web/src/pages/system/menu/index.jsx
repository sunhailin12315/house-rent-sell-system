import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Modal, message, Select,
  Popconfirm, Row, Col, Result, InputNumber, TreeSelect
} from 'antd'
import { PlusOutlined, SearchOutlined, ReloadOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons'
import { menuApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'

const TYPE_TAG = { M: { text: '目录', color: 'geekblue' }, C: { text: '菜单', color: 'green' }, F: { text: '按钮', color: 'orange' } }

/**
 * 菜单管理：树形表格 + CRUD。类型 M目录/C菜单/F按钮，权限标识 perms 与后端 @PreAuthorize 对应。
 */
export default function MenuPage() {
  const { hasPerm } = useAuth()
  const [data, setData] = useState([])
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()
  const [treeOptions, setTreeOptions] = useState([])

  const [editOpen, setEditOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [editForm] = Form.useForm()
  const [menuType, setMenuType] = useState('C')
  const [saving, setSaving] = useState(false)

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await menuApi.list(params)
      setData(res.data || [])
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('system:menu:list')) {
      load(searchForm.getFieldsValue())
      menuApi.treeselect().then((res) => setTreeOptions(toTreeSelect(res.data || []))).catch(() => {})
    }
  }, [hasPerm, load, searchForm])

  if (!hasPerm('system:menu:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问菜单管理" />
  }

  const toTreeSelect = (nodes) =>
    (nodes || []).map((n) => ({
      value: n.id,
      title: n.label,
      children: n.children ? toTreeSelect(n.children) : undefined
    }))

  const onSearch = (values) => load(values)
  const onReset = () => {
    searchForm.resetFields()
    load({})
  }

  const openAdd = (parentId) => {
    setEditingId(null)
    setMenuType('C')
    editForm.resetFields()
    editForm.setFieldsValue({ parentId: parentId ?? 0, menuType: 'C', visible: '0', status: '0', orderNum: 0 })
    setEditOpen(true)
  }

  const openEdit = (record) => {
    setEditingId(record.id)
    setMenuType(record.menuType)
    editForm.setFieldsValue({
      parentId: record.parentId || 0,
      menuType: record.menuType,
      menuName: record.menuName,
      orderNum: record.orderNum,
      path: record.path,
      component: record.component,
      perms: record.perms,
      icon: record.icon,
      visible: record.visible,
      status: record.status,
      remark: record.remark
    })
    setEditOpen(true)
  }

  const onSave = async () => {
    const values = await editForm.validateFields()
    setSaving(true)
    try {
      if (editingId) {
        await menuApi.edit({ id: editingId, ...values })
        message.success('修改成功')
      } else {
        await menuApi.add(values)
        message.success('新增成功')
      }
      setEditOpen(false)
      load(searchForm.getFieldsValue())
      menuApi.treeselect().then((res) => setTreeSelect(res.data || [])).catch(() => {})
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (id) => {
    await menuApi.remove(id)
    message.success('删除成功')
    load(searchForm.getFieldsValue())
  }

  const columns = [
    { title: '菜单名称', dataIndex: 'menuName', width: 200, fixed: 'left' },
    { title: '排序', dataIndex: 'orderNum', width: 70 },
    {
      title: '类型', dataIndex: 'menuType', width: 80,
      render: (v) => { const t = TYPE_TAG[v] || { text: v, color: 'default' }; return <Tag color={t.color}>{t.text}</Tag> }
    },
    { title: '权限标识', dataIndex: 'perms', width: 200, render: (v) => v ? <code>{v}</code> : '-' },
    { title: '路由地址', dataIndex: 'path', width: 130, ellipsis: true },
    { title: '组件路径', dataIndex: 'component', width: 180, ellipsis: true },
    {
      title: '状态', dataIndex: 'status', width: 80,
      render: (v) => <Tag color={v === '0' ? 'success' : 'error'}>{v === '0' ? '正常' : '停用'}</Tag>
    },
    {
      title: '可见', dataIndex: 'visible', width: 80,
      render: (v) => <Tag color={v === '0' ? 'success' : 'default'}>{v === '0' ? '显示' : '隐藏'}</Tag>
    },
    {
      title: '操作', key: 'action', width: 220, fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          {record.menuType !== 'F' && (
            <PermButton perm="system:menu:add" type="link" size="small" onClick={() => openAdd(record.id)}>新增</PermButton>
          )}
          <PermButton perm="system:menu:edit" type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>编辑</PermButton>
          <Popconfirm title={`确定删除菜单【${record.menuName}】？`} onConfirm={() => onDelete(record.id)} okText="删除" cancelText="取消">
            <PermButton perm="system:menu:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="menuName" label="菜单名称">
            <Input placeholder="菜单名称" allowClear style={{ width: 150 }} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select placeholder="全部" allowClear style={{ width: 100 }}
              options={[{ value: '0', label: '正常' }, { value: '1', label: '停用' }]} />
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
          <PermButton perm="system:menu:add" type="primary" icon={<PlusOutlined />} onClick={() => openAdd(0)}>新增根菜单</PermButton>
        </Space>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={data}
          loading={loading}
          pagination={false}
          scroll={{ x: 1300 }}
          defaultExpandAllRows
        />
      </Card>

      <Modal
        title={editingId ? '编辑菜单' : '新增菜单'}
        open={editOpen}
        onOk={onSave}
        onCancel={() => setEditOpen(false)}
        confirmLoading={saving}
        destroyOnClose
        width={640}
      >
        <Form form={editForm} layout="vertical" onValuesChange={(changed) => {
          if (changed.menuType) setMenuType(changed.menuType)
        }}>
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="parentId" label="上级菜单" rules={[{ required: true }]}>
                <TreeSelect
                  treeData={[{ value: 0, title: '根目录', children: treeOptions }]}
                  treeDefaultExpandAll
                  showSearch
                  treeNodeFilterProp="title"
                  placeholder="选择上级菜单"
                />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="menuType" label="菜单类型" rules={[{ required: true }]}>
                <Select options={[
                  { value: 'M', label: '目录（一级导航）' },
                  { value: 'C', label: '菜单（页面）' },
                  { value: 'F', label: '按钮（权限点）' }
                ]} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="menuName" label="菜单名称" rules={[{ required: true, message: '请输入菜单名称' }]}>
                <Input placeholder="菜单名称" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="orderNum" label="显示顺序">
                <InputNumber min={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            {menuType !== 'F' && (
              <>
                <Col span={12}>
                  <Form.Item name="path" label="路由地址" rules={[{ required: true, message: '请输入路由地址' }]}>
                    <Input placeholder="如：user" />
                  </Form.Item>
                </Col>
                <Col span={12}>
                  <Form.Item name="icon" label="图标">
                    <Input placeholder="图标名（如 setting）" />
                  </Form.Item>
                </Col>
              </>
            )}
            {menuType === 'C' && (
              <Col span={12}>
                <Form.Item name="component" label="组件路径" rules={[{ required: true, message: '请输入组件路径' }]}>
                  <Input placeholder="如：system/user/index" />
                </Form.Item>
              </Col>
            )}
            {menuType !== 'M' && (
              <Col span={12}>
                <Form.Item name="perms" label="权限标识" rules={[{ required: true, message: '请输入权限标识' }]}>
                  <Input placeholder="如：system:user:list" />
                </Form.Item>
              </Col>
            )}
            <Col span={12}>
              <Form.Item name="visible" label="显示状态">
                <Select options={[{ value: '0', label: '显示' }, { value: '1', label: '隐藏' }]} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="status" label="菜单状态">
                <Select options={[{ value: '0', label: '正常' }, { value: '1', label: '停用' }]} />
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="remark" label="备注">
                <Input.TextArea rows={2} />
              </Form.Item>
            </Col>
          </Row>
        </Form>
      </Modal>
    </div>
  )
}