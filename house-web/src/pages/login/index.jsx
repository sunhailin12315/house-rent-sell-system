import { useState } from 'react'
import { Form, Input, Button, Card, Tabs, message, Row, Col, Typography } from 'antd'
import { UserOutlined, LockOutlined, PhoneOutlined, MailOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { authApi } from '../../api'
import { useAuth } from '../../context/AuthContext'

const { Title } = Typography

/**
 * 登录 / 注册页。登录成功保存 token 并刷新认证上下文；注册为会员自助注册。
 */
export default function Login() {
  const navigate = useNavigate()
  const { load } = useAuth()
  const [tabKey, setTabKey] = useState('login')
  const [loading, setLoading] = useState(false)
  const [regLoading, setRegLoading] = useState(false)

  const onLogin = async (values) => {
    setLoading(true)
    try {
      const res = await authApi.login(values)
      localStorage.setItem('house-token', res.data)
      await load()
      message.success('登录成功')
      navigate('/', { replace: true })
    } catch (e) {
      /* 错误提示已由拦截器统一处理 */
    } finally {
      setLoading(false)
    }
  }

  const onRegister = async (values) => {
    setRegLoading(true)
    try {
      await authApi.register(values)
      message.success('注册成功，请登录')
      setTabKey('login')
    } catch (e) {
      /* ignore */
    } finally {
      setRegLoading(false)
    }
  }

  const loginForm = (
    <Form onFinish={onLogin} size="large" initialValues={{ username: 'admin', password: 'admin123' }}>
      <Form.Item name="username" rules={[{ required: true, message: '请输入用户名' }]}>
        <Input prefix={<UserOutlined />} placeholder="用户名" allowClear />
      </Form.Item>
      <Form.Item name="password" rules={[{ required: true, message: '请输入密码' }]}>
        <Input.Password prefix={<LockOutlined />} placeholder="密码" allowClear />
      </Form.Item>
      <Form.Item>
        <Button type="primary" htmlType="submit" loading={loading} block>
          登 录
        </Button>
      </Form.Item>
    </Form>
  )

  const registerForm = (
    <Form
      onFinish={onRegister}
      size="middle"
      scrollToFirstError
    >
      <Row gutter={12}>
        <Col span={12}>
          <Form.Item name="username" rules={[{ required: true, message: '请输入用户名' }, { min: 3, message: '至少3个字符' }]}>
            <Input prefix={<UserOutlined />} placeholder="用户名 *" />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item name="nickname" rules={[{ required: false }]}>
            <Input placeholder="昵称（默认同用户名）" />
          </Form.Item>
        </Col>
      </Row>
      <Row gutter={12}>
        <Col span={12}>
          <Form.Item name="password" rules={[{ required: true, message: '请输入密码' }, { min: 6, message: '至少6位' }]}>
            <Input.Password prefix={<LockOutlined />} placeholder="密码 *" />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item
            name="confirmPassword"
            dependencies={['password']}
            rules={[
              { required: true, message: '请再次输入密码' },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('password') === value) return Promise.resolve()
                  return Promise.reject(new Error('两次输入的密码不一致'))
                }
              })
            ]}
          >
            <Input.Password prefix={<LockOutlined />} placeholder="确认密码 *" />
          </Form.Item>
        </Col>
      </Row>
      <Row gutter={12}>
        <Col span={12}>
          <Form.Item name="mobile" rules={[{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }]}>
            <Input prefix={<PhoneOutlined />} placeholder="手机号" allowClear />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item name="email" rules={[{ type: 'email', message: '邮箱格式不正确' }]}>
            <Input prefix={<MailOutlined />} placeholder="邮箱" allowClear />
          </Form.Item>
        </Col>
      </Row>
      <Form.Item>
        <Button type="primary" htmlType="submit" loading={regLoading} block>
          注 册
        </Button>
      </Form.Item>
    </Form>
  )

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: 'linear-gradient(135deg, #1677ff 0%, #0958d9 55%, #002c8c 100%)'
      }}
    >
      <Card style={{ width: 420, boxShadow: '0 8px 32px rgba(0,0,0,0.25)' }} variant="borderless">
        <div style={{ textAlign: 'center', marginBottom: 16 }}>
          <Title level={3} style={{ margin: 0 }}>二手房租售管理系统</Title>
          <div style={{ color: '#888', marginTop: 4 }}>Spring Boot 3 + React · 毕业设计</div>
        </div>
        <Tabs
          activeKey={tabKey}
          onChange={setTabKey}
          centered
          items={[
            { key: 'login', label: '登录', children: loginForm },
            { key: 'register', label: '注册', children: registerForm }
          ]}
        />
      </Card>
    </div>
  )
}