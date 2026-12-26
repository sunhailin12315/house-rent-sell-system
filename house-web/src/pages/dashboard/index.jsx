import { useEffect, useState } from 'react'
import { Card, Col, Row, Statistic, Result, Spin, Button, Space } from 'antd'
import {
  HomeOutlined, BankOutlined, KeyOutlined, TagOutlined,
  ClockCircleOutlined, PayCircleOutlined
} from '@ant-design/icons'
import ReactECharts from 'echarts-for-react'
import { statApi } from '../../api'
import { useAuth } from '../../context/AuthContext'

/**
 * 数据统计仪表盘：总览卡片 + 月度趋势（订单量/成交额）+ 小区维度房源统计。
 * 权限：stat:dashboard:view；导出按钮需 stat:dashboard:export。
 */
export default function Dashboard() {
  const { hasPerm } = useAuth()
  const [loading, setLoading] = useState(true)
  const [overview, setOverview] = useState(null)
  const [trend, setTrend] = useState([])
  const [community, setCommunity] = useState([])

  useEffect(() => {
    if (!hasPerm('stat:dashboard:view')) return
    Promise.all([statApi.overview(), statApi.trend(6), statApi.community()])
      .then(([ov, tr, cs]) => {
        setOverview(ov.data)
        setTrend(tr.data || [])
        setCommunity(cs.data || [])
      })
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [hasPerm])

  if (!hasPerm('stat:dashboard:view')) {
    return <Result status="403" title="403" subTitle="没有权限查看统计报表" />
  }
  if (loading || !overview) {
    return (
      <div style={{ textAlign: 'center', padding: 80 }}>
        <Spin size="large" />
      </div>
    )
  }

  const months = trend.map((t) => t.month)
  const orderOption = {
    title: { text: '月度订单量趋势', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    legend: { bottom: 0 },
    grid: { left: 40, right: 20, top: 40, bottom: 40 },
    xAxis: { type: 'category', data: months },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: '租房订单', type: 'line', smooth: true, data: trend.map((t) => t.leaseOrderCount) },
      { name: '售房订单', type: 'line', smooth: true, data: trend.map((t) => t.sellOrderCount) }
    ]
  }
  const amountOption = {
    title: { text: '月度成交额趋势（元）', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    legend: { bottom: 0 },
    grid: { left: 60, right: 20, top: 40, bottom: 40 },
    xAxis: { type: 'category', data: months },
    yAxis: { type: 'value' },
    series: [
      { name: '租房成交额', type: 'bar', data: trend.map((t) => Number(t.leaseAmount || 0)) },
      { name: '售房成交额', type: 'bar', data: trend.map((t) => Number(t.sellAmount || 0)) }
    ]
  }
  const communityOption = {
    title: { text: '小区房源分布', left: 'center', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'axis' },
    legend: { bottom: 0 },
    grid: { left: 40, right: 20, top: 40, bottom: 40 },
    xAxis: { type: 'category', data: community.map((c) => c.communityName) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: '租房房源', type: 'bar', data: community.map((c) => c.leaseCount) },
      { name: '售房房源', type: 'bar', data: community.map((c) => c.sellCount) }
    ]
  }

  return (
    <div>
      <Space style={{ marginBottom: 16 }}>
        {hasPerm('stat:dashboard:export') && (
          <Button onClick={() => statApi.exportExcel()}>导出统计</Button>
        )}
      </Space>
      <Row gutter={[16, 16]}>
        <Col xs={12} md={6}>
          <Card><Statistic title="小区数量" value={overview.communityCount} prefix={<HomeOutlined />} suffix="个" /></Card>
        </Col>
        <Col xs={12} md={6}>
          <Card><Statistic title="楼栋数量" value={overview.buildingCount} prefix={<BankOutlined />} suffix="栋" /></Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic
              title="在租房源 / 已租"
              value={overview.leaseAvailable}
              prefix={<KeyOutlined />}
              suffix={<span style={{ fontSize: 14 }}>/ {overview.leaseRented} 套</span>}
            />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic
              title="在售房源 / 已售"
              value={overview.sellAvailable}
              prefix={<TagOutlined />}
              suffix={<span style={{ fontSize: 14 }}>/ {overview.sellSold} 套</span>}
            />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic
              title="待审核订单"
              value={(overview.pendingLeaseOrders || 0) + (overview.pendingSellOrders || 0)}
              prefix={<ClockCircleOutlined />}
              suffix={<span style={{ fontSize: 14 }}>（租 {overview.pendingLeaseOrders} / 售 {overview.pendingSellOrders}）</span>}
              valueStyle={{ color: overview.pendingLeaseOrders + overview.pendingSellOrders > 0 ? '#cf1322' : undefined }}
            />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic
              title="租房成交额"
              value={Number(overview.leasePaidAmount || 0)}
              precision={2}
              prefix={<PayCircleOutlined />}
              suffix="元"
            />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic
              title="售房成交额"
              value={Number(overview.sellPaidAmount || 0)}
              precision={2}
              prefix={<PayCircleOutlined />}
              suffix="元"
              valueStyle={{ color: '#3f8600' }}
            />
          </Card>
        </Col>
        <Col xs={24} md={12}>
          <Card><ReactECharts option={orderOption} style={{ height: 300 }} /></Card>
        </Col>
        <Col xs={24} md={12}>
          <Card><ReactECharts option={amountOption} style={{ height: 300 }} /></Card>
        </Col>
        <Col span={24}>
          <Card><ReactECharts option={communityOption} style={{ height: 300 }} /></Card>
        </Col>
      </Row>
    </div>
  )
}