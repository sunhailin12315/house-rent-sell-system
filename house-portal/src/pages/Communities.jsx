import { useEffect, useState } from 'react'
import { portalApi } from '../api/portal'
import CommunityCard from '../components/CommunityCard'
import Pagination from '../components/Pagination'
import EmptyState from '../components/EmptyState'

const PAGE_SIZE = 9

/** 小区大全：keyword 搜索 + 卡片网格 + 分页 */
export default function Communities() {
  const [keyword, setKeyword] = useState('')
  const [query, setQuery] = useState('')
  const [pageNum, setPageNum] = useState(1)
  const [data, setData] = useState(null)

  useEffect(() => {
    setData(null)
    const params = { pageNum, pageSize: PAGE_SIZE }
    if (query) params.keyword = query
    portalApi.communities(params).then((r) => setData(r.data)).catch(() => setData({ records: [], total: 0 }))
  }, [query, pageNum])

  return (
    <div className="mx-auto w-full max-w-[1200px] px-4 py-8">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-bold text-ink-1">小区大全</h1>
          <p className="mt-1 text-xs text-ink-3">配套成熟的精选社区 · 支持按名称/区域搜索</p>
        </div>
        <div className="flex gap-2">
          <input className="input-box h-10 w-64 text-sm" placeholder="搜索小区名或区域"
            value={keyword} onChange={(e) => setKeyword(e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Enter') { setQuery(keyword); setPageNum(1) } }} />
          <button type="button" className="btn-primary h-10 px-5 text-sm" onClick={() => { setQuery(keyword); setPageNum(1) }}>搜索</button>
        </div>
      </div>

      {data == null && <div className="py-20 text-center text-sm text-ink-3">加载中…</div>}
      {data != null && data.records.length === 0 && <EmptyState text="没有找到相关小区" hint="换个关键词试试" />}
      {data != null && data.records.length > 0 && (
        <>
          <div className="mt-6 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {data.records.map((c) => <CommunityCard key={c.id} community={c} />)}
          </div>
          <div className="mt-8">
            <Pagination current={pageNum} total={data.total} pageSize={PAGE_SIZE} onChange={setPageNum} />
          </div>
        </>
      )}
    </div>
  )
}