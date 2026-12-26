import { useEffect, useState } from 'react'
import { favoriteApi } from '../../api/portal'
import HouseCard from '../../components/HouseCard'
import EmptyState from '../../components/EmptyState'
import { isInvalidHouse } from '../../utils/constants'

/** 我的收藏：租/售 Tab；失效收藏（下架/已成交）置灰标记 */
export default function UserFavorites() {
  const [category, setCategory] = useState('lease')
  const [data, setData] = useState(null)

  useEffect(() => {
    setData(null)
  }, [category])

  useEffect(() => {
    favoriteApi.list({ houseKind: category, pageNum: 1, pageSize: 12 })
      .then((r) => setData(r.data))
      .catch(() => setData({ records: [], total: 0 }))
  }, [category])

  return (
    <div>
      <div className="flex gap-2">
        {[['lease', '收藏的租房'], ['sell', '收藏的二手房']].map(([k, label]) => (
          <button key={k} type="button" onClick={() => setCategory(k)}
            className={`rounded-lg px-4 py-2 text-sm transition-colors ${category === k ? 'bg-navy font-semibold text-white' : 'border border-line bg-white text-ink-2 hover:bg-tint'}`}>
            {label}
          </button>
        ))}
      </div>
      {data == null && <div className="py-16 text-center text-sm text-ink-3">加载中…</div>}
      {data != null && data.records.length === 0 && <EmptyState text="暂无收藏" hint="点房源卡片右上角的心形即可收藏" />}
      {data != null && data.records.length > 0 && (
        <div className="mt-5 grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-3">
          {data.records.map((h) => <HouseCard key={h.id} house={h} invalid={isInvalidHouse(h)} />)}
        </div>
      )}
    </div>
  )
}