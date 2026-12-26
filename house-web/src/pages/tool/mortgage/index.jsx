import { useMemo, useState } from 'react'
import { Card, Form, InputNumber, Radio, Button, Space, Table, Statistic, Row, Col, Alert, Divider, Result } from 'antd'
import { CalculatorOutlined } from '@ant-design/icons'
import { useAuth } from '../../../context/AuthContext'

/**
 * 房贷计算器（纯前端功能，论文工具模块）：
 * 等额本息 / 等额本金两种还款方式，输出月供、总利息、总还款与完整分期表。
 * 公式：
 *  等额本息  月供 M = P·r·(1+r)^n / ((1+r)^n − 1)，r=月利率，n=总期数
 *  等额本金  第i期还款 = P/n + (P − 已还本金)·r，逐月递减
 */
export default function MortgagePage() {
  const { hasPerm } = useAuth()
  const [form] = Form.useForm()
  const [result, setResult] = useState(null)

  if (!hasPerm('tool:mortgage:view')) {
    return <Result status="403" title="403" subTitle="没有权限使用房贷计算器" />
  }

  const calculate = () => {
    const values = form.getFieldsValue()
    const principal = Number(values.amount) * 10000 // 万元 → 元
    const years = Number(values.years)
    const annualRate = Number(values.rate) / 100
    if (!principal || principal <= 0 || !years || years <= 0) return
    const r = annualRate / 12
    const n = Math.round(years * 12)

    const rows = []
    let totalInterest = 0

    if (values.method === 'equalPayment') {
      // 等额本息
      const factor = Math.pow(1 + r, n)
      const monthly = r === 0 ? principal / n : (principal * r * factor) / (factor - 1)
      let remaining = principal
      for (let i = 1; i <= n; i++) {
        const interest = remaining * r
        const principalPart = monthly - interest
        remaining -= principalPart
        totalInterest += interest
        rows.push({
          no: i,
          payment: monthly,
          principal: principalPart,
          interest,
          remaining: Math.max(remaining, 0)
        })
      }
      setResult({
        method: '等额本息',
        monthly: monthly,
        firstPayment: monthly,
        lastPayment: monthly,
        totalInterest,
        totalPayment: principal + totalInterest,
        rows
      })
    } else {
      // 等额本金
      const monthlyPrincipal = principal / n
      let remaining = principal
      for (let i = 1; i <= n; i++) {
        const interest = remaining * r
        const payment = monthlyPrincipal + interest
        remaining -= monthlyPrincipal
        totalInterest += interest
        rows.push({
          no: i,
          payment,
          principal: monthlyPrincipal,
          interest,
          remaining: Math.max(remaining, 0)
        })
      }
      setResult({
        method: '等额本金',
        monthly: null,
        firstPayment: rows[0].payment,
        lastPayment: rows[n - 1].payment,
        totalInterest,
        totalPayment: principal + totalInterest,
        rows
      })
    }
  }

  const fmt = (v) => (v == null ? '-' : Number(v).toLocaleString('zh-CN', { maximumFractionDigits: 2 }))

  const columns = useMemo(
    () => [
      { title: '期数', dataIndex: 'no', width: 70, fixed: 'left' },
      { title: '月供(元)', dataIndex: 'payment', width: 120, render: fmt },
      { title: '本金(元)', dataIndex: 'principal', width: 120, render: fmt },
      { title: '利息(元)', dataIndex: 'interest', width: 120, render: fmt },
      { title: '剩余本金(元)', dataIndex: 'remaining', width: 140, render: fmt }
    ],
    []
  )

  return (
    <div>
      <Card title={<Space><CalculatorOutlined /> 房贷计算器</Space>} style={{ maxWidth: 900, margin: '0 auto' }}>
        <Form
          form={form}
          layout="inline"
          initialValues={{ amount: 100, years: 30, rate: 3.1, method: 'equalPayment' }}
          style={{ rowGap: 12 }}
        >
          <Form.Item name="amount" label="贷款金额(万元)" rules={[{ required: true }]}>
            <InputNumber min={1} max={10000} step={10} style={{ width: 130 }} />
          </Form.Item>
          <Form.Item name="years" label="贷款年限(年)" rules={[{ required: true }]}>
            <InputNumber min={1} max={50} style={{ width: 100 }} />
          </Form.Item>
          <Form.Item name="rate" label="年利率(%)" rules={[{ required: true }]}>
            <InputNumber min={0.1} max={20} step={0.05} style={{ width: 110 }} />
          </Form.Item>
          <Form.Item name="method" label="还款方式">
            <Radio.Group>
              <Radio value="equalPayment">等额本息</Radio>
              <Radio value="equalPrincipal">等额本金</Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item>
            <Button type="primary" onClick={calculate}>开始计算</Button>
          </Form.Item>
        </Form>

        {result && (
          <>
            <Divider />
            <Row gutter={16}>
              <Col span={6}>
                <Statistic title="还款方式" value={result.method} valueStyle={{ fontSize: 20 }} />
              </Col>
              <Col span={6}>
                <Statistic
                  title={result.method === '等额本息' ? '每月月供' : '首月月供'}
                  value={fmt(result.method === '等额本息' ? result.monthly : result.firstPayment)}
                  precision={2}
                  suffix="元"
                  valueStyle={{ color: '#cf1322' }}
                />
              </Col>
              <Col span={6}>
                <Statistic title="总利息" value={fmt(result.totalInterest)} precision={2} suffix="元" valueStyle={{ color: '#faad14' }} />
              </Col>
              <Col span={6}>
                <Statistic title="还款总额" value={fmt(result.totalPayment)} precision={2} suffix="元" />
              </Col>
            </Row>
            {result.method === '等额本金' && (
              <Alert
                style={{ marginTop: 12 }}
                type="info"
                showIcon
                message={`等额本金逐月递减：首月 ${fmt(result.firstPayment)} 元 → 末月 ${fmt(result.lastPayment)} 元，每月约递减 ${fmt((result.firstPayment - result.lastPayment) / Math.max(result.rows.length - 1, 1))} 元`}
              />
            )}
            <Table
              style={{ marginTop: 16 }}
              rowKey="no"
              size="small"
              columns={columns}
              dataSource={result.rows}
              scroll={{ x: 620, y: 320 }}
              pagination={{ pageSize: 12, showSizeChanger: true, pageSizeOptions: [12, 24, 60, 120] }}
            />
          </>
        )}
      </Card>
    </div>
  )
}