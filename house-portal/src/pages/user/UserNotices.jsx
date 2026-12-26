import { useEffect, useState } from 'react'
import { noticeApi } from '../../api/notice'
import { toast } from '../../api/request'
import EmptyState from '../../components/EmptyState'
import { fmtTime } from '../../utils/format'

/** 消息通知：列表 + 单条已读 + 全部已读 */
export default function UserNotices() {
  const [data, setData] = useState(null)

  const refresh = () => {
    noticeApi.list({ pageNum: 1, pageSize: 20 }).then((r) => setData(r.data)).catch(() => setData({ records: [], total: 0 }))
  }
  useEffect(refresh, [])

  const read = (n) => {
    if (n.readFlag === 1) return
    noticeApi.read(n.id).then(refresh).catch(() => {})
  }
  const readAll = () => {
    noticeApi.readAll().then(() => { toast('已全部标记已读', 'ok'); refresh() }).catch(() => {})
  }

  if (data == null) return <div className="py-16 text-center text-sm text-ink-3">加载中…</div>
  if (data.records.length === 0) return <EmptyState text="暂无通知" hint="订单审核、预约确认等事件会在这里通知你" />

  return (
    <div>
      <div className="flex justify-end">
        <button type="button" className="text-xs font-medium text-steel hover:underline" onClick={readAll}>全部已读</button>
      </div>
      {data.records.map((n) => (
        <button key={n.id} type="button" onClick={() => read(n)}
          className={`card mb-3 block w-full p-4 text-left transition-colors hover:bg-input ${n.readFlag === 0 ? 'border-l-4 border-navy' : ''}`}>
          <div className="flex items-center justify-between gap-3">
            <span className={`text-sm font-medium ${n.readFlag === 0 ? 'text-ink-1' : 'text-ink-2'}`}>
              {n.readFlag === 0 && <span className="mr-1.5 inline-block h-1.5 w-1.5 rounded-full bg-price align-middle" />}
              {n.title}
            </span>
            <span className="shrink-0 text-xs text-ink-3">{fmtTime(n.createTime)}</span>
          </div>
          <p className={`mt-1.5 text-xs leading-5 ${n.readFlag === 0 ? 'text-ink-2' : 'text-ink-3'}`}>{n.content}</p>
        </button>
      ))}
    </div>
  )
}