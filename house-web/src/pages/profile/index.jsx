import { useEffect, useState } from 'react'
import { Card, Form, Input, Button, Radio, Upload, message, Row, Col, Avatar, Divider } from 'antd'
import { UserOutlined, CameraOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { userApi, uploadFile } from '../../api'
import { useAuth } from '../../context/AuthContext'

/**
 * 个人中心：基本资料（昵称/手机/邮箱/性别/头像上传） + 修改密码。
 * 改密成功后服务端清除令牌缓存 → 强制重新登录。
 */
export default function Profile() {
  const navigate = useNavigate()
  const { load, clear } = useAuth()
  const [profileForm] = Form.useForm()
  const [pwdForm] = Form.useForm()
  const [avatar, setAvatar] = useState('')
  const [saving, setSaving] = useState(false)
  const [changing, setChanging] = useState(false)

  useEffect(() => {
    userApi.profile().then((res) => {
      const u = res.data || {}
      profileForm.setFieldsValue({
        nickname: u.nickname,
        mobile: u.mobile,
        email: u.email,
        gender: u.gender ?? 0
      })
      setAvatar(u.avatar || '')
    })
  }, [profileForm])

  const onSaveProfile = async (values) => {
    setSaving(true)
    try {
      await userApi.updateProfile({ ...values, avatar })
      message.success('资料已更新')
      await load()
    } finally {
      setSaving(false)
    }
  }

  const onChangePwd = async (values) => {
    setChanging(true)
    try {
      await userApi.updatePwd({
        oldPassword: values.oldPassword,
        newPassword: values.newPassword
      })
      message.success('密码修改成功，请重新登录')
      clear()
      navigate('/login', { replace: true })
    } finally {
      setChanging(false)
    }
  }

  const uploadProps = {
    showUploadList: false,
    beforeUpload: (file) => {
      const isImage = /^image\//.test(file.type)
      if (!isImage) {
        message.error('只能上传图片文件')
        return Upload.LIST_IGNORE
      }
      if (file.size / 1024 / 1024 > 10) {
        message.error('图片不能超过 10MB')
        return Upload.LIST_IGNORE
      }
      uploadFile(file).then((res) => {
        setAvatar(res.data)
        message.success('头像上传成功，记得保存资料')
      })
      return Upload.LIST_IGNORE
    }
  }

  return (
    <Row gutter={16}>
      <Col xs={24} md={12}>
        <Card title="基本资料">
          <div style={{ textAlign: 'center', marginBottom: 16 }}>
            <Upload {...uploadProps}>
              <Avatar size={80} src={avatar || undefined} icon={<UserOutlined />} style={{ cursor: 'pointer' }} />
              <div style={{ color: '#999', marginTop: 8, fontSize: 12 }}>
                <CameraOutlined /> 点击更换头像
              </div>
            </Upload>
          </div>
          <Form form={profileForm} onFinish={onSaveProfile} labelCol={{ span: 6 }} wrapperCol={{ span: 16 }}>
            <Form.Item label="用户名">
              <Input value={profileForm.getFieldValue('username') || undefined} disabled placeholder="用户名不可修改" />
            </Form.Item>
            <Form.Item label="昵称" name="nickname" rules={[{ required: true, message: '请输入昵称' }]}>
              <Input placeholder="昵称" />
            </Form.Item>
            <Form.Item label="手机号" name="mobile" rules={[{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }]}>
              <Input placeholder="手机号" allowClear />
            </Form.Item>
            <Form.Item label="邮箱" name="email" rules={[{ type: 'email', message: '邮箱格式不正确' }]}>
              <Input placeholder="邮箱" allowClear />
            </Form.Item>
            <Form.Item label="性别" name="gender">
              <Radio.Group>
                <Radio value={0}>未知</Radio>
                <Radio value={1}>男</Radio>
                <Radio value={2}>女</Radio>
              </Radio.Group>
            </Form.Item>
            <Form.Item wrapperCol={{ offset: 6 }}>
              <Button type="primary" htmlType="submit" loading={saving}>保存资料</Button>
            </Form.Item>
          </Form>
        </Card>
      </Col>
      <Col xs={24} md={12}>
        <Card title="修改密码">
          <Form form={pwdForm} onFinish={onChangePwd} labelCol={{ span: 6 }} wrapperCol={{ span: 16 }}>
            <Form.Item label="原密码" name="oldPassword" rules={[{ required: true, message: '请输入原密码' }]}>
              <Input.Password placeholder="原密码" />
            </Form.Item>
            <Form.Item label="新密码" name="newPassword" rules={[{ required: true, message: '请输入新密码' }, { min: 6, message: '至少6位' }]}>
              <Input.Password placeholder="新密码（至少6位）" />
            </Form.Item>
            <Form.Item
              label="确认密码"
              name="confirmPassword"
              dependencies={['newPassword']}
              rules={[
                { required: true, message: '请确认新密码' },
                ({ getFieldValue }) => ({
                  validator(_, value) {
                    if (!value || getFieldValue('newPassword') === value) return Promise.resolve()
                    return Promise.reject(new Error('两次输入的新密码不一致'))
                  }
                })
              ]}
            >
              <Input.Password placeholder="确认新密码" />
            </Form.Item>
            <Divider style={{ margin: '8px 0' }} />
            <Form.Item wrapperCol={{ offset: 6 }}>
              <Button type="primary" danger htmlType="submit" loading={changing}>
                修改密码（需重新登录）
              </Button>
            </Form.Item>
          </Form>
        </Card>
      </Col>
    </Row>
  )
}