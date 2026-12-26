import { useEffect, useState } from 'react'
import { orderApi } from '../../api/order'
import { toast } from '../../api/request'
import { AppointmentStatusBadge } from '../../components/StatusBadge'
import EmptyState from '../../components/EmptyState'
import { fmtTime } from '../../utils/format'

/** 我的预约：状态徽章 + 待处理可取消 */
export default function UserAppointments() {
  const [data, setData] = useState(null)

  const refresh = () => {
    orderApi.appointmentList({ pageNum: 1, pageSize: 20 }).then((r) => setData(r.data)).catch(() => setData({ records: [], total: 0 }))
  }
  useEffect(refresh, [])

  const cancel = (a) => {
    if (!window.confirm('确认取消该预约？')) return
    orderApi.appointmentCancel(a.id).then(() => { toast('预约已取消', 'ok'); refresh() }).catch(() => {})
  }

  if (data == null) return <div className="py-16 text-center text-sm text-ink-3">加载中…</div>
  if (data.records.length === 0) return <EmptyState text="暂无预约" hint="在房源详情页发起预约看房" />

  return (
    <div>
      {data.records.map((a) => (
        <div key={a.id} className="card mb-4 flex items-center gap-4 p-4">
          <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-lg bg-tint">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none"><path d="M3 5h18v16H3V5z M3 10h18 M8 3v4 M16 3v4" stroke="#3E6C9E" strokeWidth="1.8" strokeLinecap="round" /></svg>
          </div>
          <div className="min-w-0 flex-1">
            <div className="truncate text-sm font-medium text-ink-1">{a.houseAddress || '房源'}</div>
            <div className="mt-1 text-xs text-ink-2">看房时间 {fmtTime(a.appointTime)} · 联系人 {a.contactName || '—'}</div>
            {a.remark && <div className="mt-1 text-xs text-ink-3">备注：{a.remark}</div>}
          </div>
          <div className="flex shrink-0 flex-col items-end gap-2">
            <AppointmentStatusBadge status={a.status} />
            {a.status === 0 && (
              <button type="button" className="btn-outline h-8 px-3 text-xs" onClick={() => cancel(a)}>取消预约</button>
            )}
          </div>
        </div>
      ))}
    </div>
  )
}