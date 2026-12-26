import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { orderApi } from '../../api/order'
import { toast } from '../../api/request'
import { OrderStatusBadge } from '../../components/StatusBadge'
import Pagination from '../../components/Pagination'
import EmptyState from '../../components/EmptyState'
import { fmtTime } from '../../utils/format'

const PAGE_SIZE = 5

/** 我的订单：租/售 Tab + 状态机操作（支付/取消/详情） */
export default function UserOrders() {
  const navigate = useNavigate()
  const [category, setCategory] = useState('lease')
  const [pageNum, setPageNum] = useState(1)
  const [data, setData] = useState(null)
  const [detail, setDetail] = useState(null)

  useEffect(() => {
    setData(null)
    setPageNum(1)
  }, [category])

  useEffect(() => {
    const call = category === 'sell' ? orderApi.sellList : orderApi.leaseList
    call({ pageNum, pageSize: PAGE_SIZE }).then((r) => setData(r.data)).catch(() => setData({ records: [], total: 0 }))
  }, [category, pageNum])

  const refresh = () => {
    const call = category === 'sell' ? orderApi.sellList : orderApi.leaseList
    call({ pageNum, pageSize: PAGE_SIZE }).then((r) => setData(r.data)).catch(() => {})
  }

  const cancel = (order) => {
    if (!window.confirm(`确认取消订单 ${order.orderNo}？`)) return
    const call = category === 'sell' ? orderApi.sellCancel : orderApi.leaseCancel
    call(order.id).then(() => { toast('订单已取消', 'ok'); refresh() }).catch(() => {})
  }

  return (
    <div>
      <div className="flex items-center justify-between">
        <div className="flex gap-2">
          {[['lease', '租房订单'], ['sell', '售房订单']].map(([k, label]) => (
            <button key={k} type="button" onClick={() => setCategory(k)}
              className={`rounded-lg px-4 py-2 text-sm transition-colors ${category === k ? 'bg-navy font-semibold text-white' : 'border border-line bg-white text-ink-2 hover:bg-tint'}`}>
              {label}
            </button>
          ))}
        </div>
      </div>

      {data == null && <div className="py-16 text-center text-sm text-ink-3">加载中…</div>}
      {data != null && data.records.length === 0 && <EmptyState text="暂无订单" hint="去首页看看在架房源吧" />}

      {data != null && data.records.map((o) => (
        <div key={o.id} className="card mt-4 flex gap-4 p-4">
          <div className="flex h-[90px] w-[120px] shrink-0 items-center justify-center rounded-lg bg-gradient-to-br from-navy to-steel text-lg font-bold text-white">
            {category === 'lease' ? '租' : '售'}
          </div>
          <div className="min-w-0 flex-1">
            <div className="truncate text-[15px] font-medium text-ink-1">{o.address}</div>
            <div className="mt-1 truncate text-xs text-ink-2">
              {[o.houseSize != null ? `${o.houseSize}㎡` : '', o.layout, o.houseType].filter(Boolean).join(' · ')}
            </div>
            <div className="mt-1 text-xs text-ink-3">订单号 {o.orderNo} · 提交于 {fmtTime(o.createTime)}</div>
            {o.status === 0 && o.auditRemark && <div className="mt-1 text-xs text-red-500">审核意见：{o.auditRemark}</div>}
          </div>
          <div className="flex shrink-0 flex-col items-end gap-2">
            <OrderStatusBadge status={o.status} />
            <span className="text-base font-bold tabular-nums text-price">¥{Number(o.userMoney ?? o.houseMoney).toLocaleString()}</span>
            <div className="flex gap-2">
              {o.status === 1 && (
                <button type="button" className="btn-primary h-8 px-3 text-xs" onClick={() => navigate(`/pay/${category}/${o.id}`)}>去支付</button>
              )}
              {(o.status === 0 || o.status === 1) && (
                <button type="button" className="btn-outline h-8 px-3 text-xs" onClick={() => cancel(o)}>取消订单</button>
              )}
              {o.status >= 3 && (
                <button type="button" className="btn-ghost h-8 px-3 text-xs border border-line" onClick={() => setDetail(o)}>查看详情</button>
              )}
            </div>
          </div>
        </div>
      ))}

      {data != null && data.total > PAGE_SIZE && (
        <div className="mt-6">
          <Pagination current={pageNum} total={data.total} pageSize={PAGE_SIZE} onChange={setPageNum} />
        </div>
      )}

      {/* 详情弹窗：完整快照 + 状态时间线 */}
      {detail && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4" onClick={(e) => e.target === e.currentTarget && setDetail(null)}>
          <div className="card max-h-[80vh] w-full max-w-lg overflow-y-auto p-6">
            <div className="flex items-center justify-between">
              <span className="text-lg font-bold text-ink-1">订单详情</span>
              <OrderStatusBadge status={detail.status} />
            </div>
            <div className="mt-4 grid gap-3 text-sm">
              {[
                ['订单编号', detail.orderNo],
                ['房源地址', detail.address],
                ['户型/面积', `${detail.layout || '—'} / ${detail.houseSize != null ? detail.houseSize + '㎡' : '—'}`],
                ['联系人', `${detail.userName || '—'} ${detail.userMobile || ''}`],
                ['支付金额', `¥${Number(detail.userMoney ?? detail.houseMoney).toLocaleString()}`],
                ['提交时间', fmtTime(detail.createTime)],
                ['支付时间', detail.payTime ? fmtTime(detail.payTime) : '—'],
                ['租期', detail.leaseStart && detail.leaseEnd ? `${detail.leaseStart} ~ ${detail.leaseEnd}` : '—']
              ].map(([k, v]) => (
                <div key={k} className="flex justify-between gap-4">
                  <span className="shrink-0 text-ink-3">{k}</span>
                  <span className="text-right font-medium text-ink-1">{v}</span>
                </div>
              ))}
            </div>
            <div className="mt-5 border-t border-line pt-4">
              <div className="text-xs font-semibold text-ink-2">状态流转</div>
              <div className="mt-3 flex items-center gap-1">
                {['提交', '审核', '支付', '完成'].map((s, i) => {
                  const reached = [true, detail.status >= 1 && detail.status !== 2, detail.status >= 3, detail.status === 4][i]
                  const broken = i === 1 && detail.status === 2
                  return (
                    <div key={s} className="flex flex-1 items-center gap-1">
                      <span className={`flex h-6 w-6 items-center justify-center rounded-full text-[10px] font-semibold ${broken ? 'bg-red-100 text-red-600' : reached ? 'bg-navy text-white' : 'bg-tint text-ink-3'}`}>
                        {i + 1}
                      </span>
                      <span className={`text-xs ${reached || broken ? 'text-ink-1' : 'text-ink-3'}`}>{s}</span>
                      {i < 3 && <span className="h-px flex-1 bg-line" />}
                    </div>
                  )
                })}
              </div>
            </div>
            <div className="mt-5 flex justify-end">
              <button type="button" className="btn-ghost h-9 px-4 text-sm" onClick={() => setDetail(null)}>关闭</button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}