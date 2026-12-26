import { useEffect, useState } from 'react'
import { Link, Navigate, useParams } from 'react-router-dom'
import { orderApi } from '../api/order'
import { useAuth } from '../context/AuthContext'
import { toast } from '../api/request'
import EmptyState from '../components/EmptyState'
import { OrderStatusBadge } from '../components/StatusBadge'
import { fmtTime } from '../utils/format'

const CHANNELS = [['ALIPAY', '支付宝', '#1677FF'], ['WECHAT', '微信支付', '#07C160']]

/** 模拟支付：仅待支付订单可进入；渠道选择为 mock（pay_record.channel 预留位） */
export default function Pay() {
  const { category, id } = useParams()
  const { loaded, isLogin } = useAuth()
  const [order, setOrder] = useState(null)
  const [channel, setChannel] = useState('ALIPAY')
  const [done, setDone] = useState(false)
  const [paying, setPaying] = useState(false)

  const fetchOrder = () => {
    const call = category === 'sell' ? orderApi.sellGet : orderApi.leaseGet
    call(id).then((r) => setOrder(r.data)).catch(() => setOrder(null))
  }
  useEffect(() => { if (isLogin) fetchOrder() }, [isLogin, category, id])

  if (!loaded) return null
  if (!isLogin) return <Navigate to={`/login?redirect=${encodeURIComponent(window.location.pathname)}`} replace />

  if (!order) return <div className="mx-auto max-w-[700px] px-4 py-16"><EmptyState text="订单不存在或无权查看" /></div>

  const isLease = category === 'lease'

  if (done) {
    return (
      <div className="mx-auto flex max-w-[700px] flex-col items-center px-4 py-20">
        <span className="flex h-16 w-16 items-center justify-center rounded-full bg-tint">
          <svg width="32" height="32" viewBox="0 0 24 24" fill="none"><path d="M5 12.5l4.5 4.5L19 7.5" stroke="#1D3557" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" /></svg>
        </span>
        <div className="mt-4 text-xl font-bold text-ink-1">支付成功</div>
        <div className="mt-1 text-sm text-ink-2">订单 {order.orderNo} · 等待卖方完成交易</div>
        <div className="mt-6 flex gap-3">
          <Link to="/user/orders" className="btn-primary h-10 px-6 text-sm">查看我的订单</Link>
          <Link to="/" className="btn-outline h-10 px-6 text-sm">回首页</Link>
        </div>
      </div>
    )
  }

  if (order.status !== 1) {
    return (
      <div className="mx-auto max-w-[700px] px-4 py-16">
        <div className="card flex flex-col items-center p-10">
          <OrderStatusBadge status={order.status} />
          <div className="mt-3 text-sm text-ink-2">当前订单状态不可支付（仅「待支付」可支付）</div>
          <Link to="/user/orders" className="btn-outline mt-5 h-9 px-5 text-sm">返回订单列表</Link>
        </div>
      </div>
    )
  }

  const pay = () => {
    setPaying(true)
    const call = isLease ? orderApi.leasePay : orderApi.sellPay
    call(order.id)
      .then(() => setDone(true))
      .catch(() => {})
      .finally(() => setPaying(false))
  }

  return (
    <div className="mx-auto w-full max-w-[700px] px-4 py-8">
      <h1 className="text-2xl font-bold text-ink-1">模拟支付</h1>
      <p className="mt-1 text-xs text-ink-3">毕业设计演示环境：无真实资金链路，点击确认即完成支付</p>

      <div className="card mt-5 p-6">
        <div className="flex items-center justify-between text-sm">
          <span className="text-ink-2">订单编号</span>
          <span className="font-medium text-ink-1">{order.orderNo}</span>
        </div>
        <div className="mt-2 flex items-center justify-between text-sm">
          <span className="text-ink-2">房源</span>
          <span className="max-w-[60%] truncate font-medium text-ink-1">{order.address}</span>
        </div>
        <div className="mt-2 flex items-center justify-between text-sm">
          <span className="text-ink-2">创建时间</span>
          <span className="text-ink-1">{fmtTime(order.createTime)}</span>
        </div>
        <div className="my-4 h-px bg-line" />
        <div className="flex items-center justify-between">
          <span className="text-sm text-ink-2">应付金额</span>
          <span className="text-2xl font-extrabold tabular-nums text-price">¥{Number(order.userMoney ?? order.houseMoney).toLocaleString()}</span>
        </div>
      </div>

      <div className="card mt-5 p-6">
        <div className="text-sm font-semibold text-ink-1">选择支付方式</div>
        <div className="mt-3 grid gap-3 sm:grid-cols-2">
          {CHANNELS.map(([key, label, color]) => (
            <button key={key} type="button" onClick={() => setChannel(key)}
              className={`flex items-center gap-3 rounded-lg border p-4 text-left transition-colors ${channel === key ? 'border-navy bg-tint' : 'border-line bg-white hover:bg-input'}`}>
              <span className="flex h-8 w-8 items-center justify-center rounded-lg text-sm font-bold text-white" style={{ background: color }}>
                {label[0]}
              </span>
              <span className="text-sm font-medium text-ink-1">{label}</span>
              {channel === key && (
                <svg className="ml-auto" width="18" height="18" viewBox="0 0 24 24" fill="none"><path d="M5 12.5l4.5 4.5L19 7.5" stroke="#1D3557" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" /></svg>
              )}
            </button>
          ))}
        </div>
        <button type="button" disabled={paying} className="btn-primary mt-5 h-11 w-full text-[15px]" onClick={pay}>
          {paying ? '支付中…' : `确认支付 ¥${Number(order.userMoney ?? order.houseMoney).toLocaleString()}`}
        </button>
        <p className="mt-2 text-center text-xs text-ink-3">并发保护：若订单已被处理，服务端将拒绝重复支付</p>
      </div>
    </div>
  )
}