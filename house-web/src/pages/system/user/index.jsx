import { useCallback, useEffect, useState } from 'react'
import {
  Table, Card, Form, Input, Button, Space, Tag, Switch, Modal, message,
  Select, Upload, Popconfirm, Row, Col, Result, InputNumber
} from 'antd'
import {
  PlusOutlined, SearchOutlined, ReloadOutlined, UploadOutlined,
  DownloadOutlined, EditOutlined, DeleteOutlined, KeyOutlined
} from '@ant-design/icons'
import { userApi, roleApi } from '../../../api'
import { useAuth } from '../../../context/AuthContext'
import PermButton from '../../../components/PermButton'
import { USER_STATUS, USER_TYPE, tagOf } from '../../../utils/dict'

/**
 * 用户管理：搜索分页、新增/编辑（分配角色）、重置密码、启停、导入导出。
 */
export default function UserPage() {
  const { hasPerm, user: me } = useAuth()
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [query, setQuery] = useState({ pageNum: 1, pageSize: 10 })
  const [loading, setLoading] = useState(false)
  const [searchForm] = Form.useForm()
  const [roles, setRoles] = useState([])

  const [editOpen, setEditOpen] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [editForm] = Form.useForm()
  const [saving, setSaving] = useState(false)

  const [pwdOpen, setPwdOpen] = useState(false)
  const [pwdTarget, setPwdTarget] = useState(null)
  const [pwdForm] = Form.useForm()

  const [importOpen, setImportOpen] = useState(false)

  const load = useCallback(async (params) => {
    setLoading(true)
    try {
      const res = await userApi.list(params)
      setData(res.data.records || [])
      setTotal(res.data.total || 0)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (hasPerm('system:user:list')) load(query)
    roleApi.all().then((res) => setRoles(res.data || [])).catch(() => {})
  }, [query, load, hasPerm])

  if (!hasPerm('system:user:list')) {
    return <Result status="403" title="403" subTitle="没有权限访问用户管理" />
  }

  const onSearch = (values) => setQuery({ ...values, pageNum: 1, pageSize: query.pageSize })
  const onReset = () => {
    searchForm.resetFields()
    setQuery({ pageNum: 1, pageSize: query.pageSize })
  }

  const openAdd = () => {
    setEditingId(null)
    editForm.resetFields()
    editForm.setFieldsValue({ userType: 'MEMBER', gender: 0, status: 0 })
    setEditOpen(true)
  }

  const openEdit = async (record) => {
    const res = await userApi.get(record.id)
    const u = res.data || {}
    setEditingId(u.id)
    editForm.setFieldsValue({
      username: u.username,
      nickname: u.nickname,
      mobile: u.mobile,
      email: u.email,
      gender: u.gender ?? 0,
      userType: u.userType,
      status: u.status ?? 0,
      roleIds: (u.roleIds || []).map(Number)
    })
    setEditOpen(true)
  }

  const onSave = async () => {
    const values = await editForm.validateFields()
    setSaving(true)
    try {
      if (editingId) {
        await userApi.edit({ id: editingId, ...values })
        message.success('修改成功')
      } else {
        await userApi.add(values)
        message.success('新增成功')
      }
      setEditOpen(false)
      load(query)
    } finally {
      setSaving(false)
    }
  }

  const onDelete = async (ids) => {
    await userApi.remove(ids)
    message.success('删除成功')
    load(query)
  }

  const onToggleStatus = async (record, checked) => {
    await userApi.changeStatus({ id: record.id, status: checked ? 0 : 1 })
    message.success(checked ? '已启用' : '已停用（该用户将被强制下线）')
    load(query)
  }

  const openResetPwd = (record) => {
    setPwdTarget(record)
    pwdForm.resetFields()
    setPwdOpen(true)
  }

  const onResetPwd = async () => {
    const values = await pwdForm.validateFields()
    await userApi.resetPwd({ id: pwdTarget.id, password: values.password })
    message.success('密码已重置，该用户需重新登录')
    setPwdOpen(false)
  }

  const onExport = () => {
    const { pageNum, pageSize, ...rest } = searchForm.getFieldsValue()
    userApi.exportExcel(rest)
  }

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: '用户名', dataIndex: 'username', width: 110 },
    { title: '昵称', dataIndex: 'nickname', width: 120, ellipsis: true },
    { title: '手机号', dataIndex: 'mobile', width: 130 },
    { title: '邮箱', dataIndex: 'email', width: 180, ellipsis: true },
    {
      title: '类型', dataIndex: 'userType', width: 90,
      render: (v) => { const t = tagOf(USER_TYPE, v); return <Tag color={t.color}>{t.text}</Tag> }
    },
    {
      title: '状态', dataIndex: 'status', width: 100,
      render: (v, record) => (
        <Switch
          checked={v === 0}
          disabled={record.username === 'admin'}
          checkedChildren="正常"
          unCheckedChildren="停用"
          onChange={(checked) => onToggleStatus(record, checked)}
        />
      )
    },
    { title: '创建时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作', key: 'action', width: 210, fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          <PermButton perm="system:user:edit" type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>编辑</PermButton>
          <PermButton perm="system:user:resetPwd" type="link" size="small" icon={<KeyOutlined />} onClick={() => openResetPwd(record)}>重置</PermButton>
          <Popconfirm
            title={`确定删除用户【${record.username}】？`}
            onConfirm={() => onDelete([record.id])}
            okText="删除" cancelText="取消"
          >
            <PermButton perm="system:user:remove" type="link" size="small" danger icon={<DeleteOutlined />}>删除</PermButton>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <div>
      <Card size="small" style={{ marginBottom: 16 }}>
        <Form form={searchForm} layout="inline" onFinish={onSearch}>
          <Form.Item name="username" label="用户名">
            <Input placeholder="用户名" allowClear style={{ width: 140 }} />
          </Form.Item>
          <Form.Item name="mobile" label="手机号">
            <Input placeholder="手机号" allowClear style={{ width: 140 }} />
          </Form.Item>
          <Form.Item name="userType" label="类型">
            <Select placeholder="全部" allowClear style={{ width: 110 }}
              options={Object.entries(USER_TYPE).map(([k, v]) => ({ value: k, label: v.text }))} />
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
          <PermButton perm="system:user:add" type="primary" icon={<PlusOutlined />} onClick={openAdd}>新增</PermButton>
          <PermButton perm="system:user:import" icon={<UploadOutlined />} onClick={() => setImportOpen(true)}>导入</PermButton>
          <PermButton perm="system:user:export" icon={<DownloadOutlined />} onClick={onExport}>导出</PermButton>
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

      {/* 新增/编辑 */}
      <Modal
        title={editingId ? '编辑用户' : '新增用户'}
        open={editOpen}
        onOk={onSave}
        onCancel={() => setEditOpen(false)}
        confirmLoading={saving}
        destroyOnClose
        width={640}
      >
        <Form form={editForm} layout="vertical">
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="username" label="用户名" rules={[{ required: true, message: '请输入用户名' }]}>
                <Input disabled={!!editingId} placeholder="登录账号" />
              </Form.Item>
            </Col>
            <Col span={12}>
              {!editingId && (
                <Form.Item name="password" label="初始密码" rules={[{ required: true, message: '请输入密码' }, { min: 6, message: '至少6位' }]}>
                  <Input.Password placeholder="至少6位" />
                </Form.Item>
              )}
            </Col>
            <Col span={12}>
              <Form.Item name="nickname" label="昵称" rules={[{ required: true, message: '请输入昵称' }]}>
                <Input placeholder="昵称" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="mobile" label="手机号" rules={[{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }]}>
                <Input placeholder="手机号" allowClear />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="email" label="邮箱" rules={[{ type: 'email', message: '邮箱格式不正确' }]}>
                <Input placeholder="邮箱" allowClear />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="gender" label="性别">
                <Select options={[{ value: 0, label: '未知' }, { value: 1, label: '男' }, { value: 2, label: '女' }]} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="userType" label="用户类型">
                <Select options={Object.entries(USER_TYPE).map(([k, v]) => ({ value: k, label: v.text }))} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="status" label="状态">
                <Select options={[{ value: 0, label: '正常' }, { value: 1, label: '停用' }]} />
              </Form.Item>
            </Col>
            <Col span={24}>
              <Form.Item name="roleIds" label="角色">
                <Select mode="multiple" placeholder="选择角色（可多选）" allowClear
                  options={roles.map((r) => ({ value: r.id, label: `${r.name}（${r.roleKey}）` }))} />
              </Form.Item>
            </Col>
          </Row>
        </Form>
      </Modal>

      {/* 重置密码 */}
      <Modal
        title={`重置密码：${pwdTarget?.username || ''}`}
        open={pwdOpen}
        onOk={onResetPwd}
        onCancel={() => setPwdOpen(false)}
        destroyOnClose
      >
        <Form form={pwdForm} layout="vertical">
          <Form.Item name="password" label="新密码" rules={[{ required: true, message: '请输入新密码' }, { min: 6, message: '至少6位' }]}>
            <Input.Password placeholder="至少6位" />
          </Form.Item>
        </Form>
      </Modal>

      {/* 导入 */}
      <Modal title="导入用户" open={importOpen} onCancel={() => setImportOpen(false)} footer={null} destroyOnClose>
        <Upload
          accept=".xlsx,.xls"
          showUploadList={false}
          beforeUpload={(file) => {
            userApi.importExcel(file).then((res) => {
              message.success(res.data || '导入成功')
              setImportOpen(false)
              load(query)
            })
            return false
          }}
        >
          <Button icon={<UploadOutlined />}>选择 Excel 文件上传</Button>
        </Upload>
        <div style={{ color: '#999', marginTop: 12, fontSize: 12 }}>
          说明：表头需包含 用户名/昵称/手机号/邮箱/性别/用户类型/初始密码；初始密码留空默认 123456；
          用户名重复将整体拒绝导入。建议先「导出」一份作为模板。
        </div>
      </Modal>
    </div>
  )
}