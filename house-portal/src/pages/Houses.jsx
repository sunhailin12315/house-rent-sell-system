import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { portalApi } from '../api/portal'
import HouseCard from '../components/HouseCard'
import Pagination from '../components/Pagination'
import EmptyState from '../components/EmptyState'

const PAGE_SIZE = 8
const LAYOUT_OPTS = ['', '1室', '2室', '3室', '4室']
const DECOR_OPTS = ['', '毛坯', '简装', '精装', '豪装']
const ORIENT_OPTS = ['', '东', '南', '西', '北', '南北', '东南', '西南']
const TYPE_OPTS = ['', '住宅', '公寓', '别墅', '平房']
const QUICK_LEASE = [['', '', '不限'], ['0', '1000', '≤1000'], ['1000', '2000', '1-2千'], ['2000', '3000', '2-3千'], ['3000', '', '3千+']]
const QUICK_SELL = [['', '', '不限'], ['0', '500000', '≤50万'], ['500000', '800000', '50-80万'], ['800000', '1200000', '80-120万'], ['1200000', '', '120万+']]
const SORTS = [['newest', '最新'], ['price_asc', '价格低-高'], ['price_desc', '价格高-低']]

/** 房源搜索页：筛选状态全部同步 URL query（可分享/回退），服务端强制已上架+可租/可售 */
export default function Houses() {
  const [params, setParams] = useSearchParams()
  const [houses, setHouses] = useState(null)
  const [communities, setCommunities] = useState([])

  const category = params.get('category') === 'sell' ? 'sell' : 'lease'
  const keyword = params.get('keyword') || ''
  const communityId = params.get('communityId') || ''
  const minPrice = params.get('minPrice') || ''
  const maxPrice = params.get('maxPrice') || ''
  const layout = params.get('layout') || ''
  const decoration = params.get('decoration') || ''
  const orientation = params.get('orientation') || ''
  const houseType = params.get('houseType') || ''
  const sort = params.get('sort') || 'newest'
  const pageNum = parseInt(params.get('pageNum') || '1', 10)
  const total = houses?.total || 0

  useEffect(() => {
    portalApi.communities({ pageNum: 1, pageSize: 100 }).then((r) => setCommunities(r.data.records || [])).catch(() => {})
  }, [])

  useEffect(() => {
    setHouses(null)
    const query = { category, pageNum, pageSize: PAGE_SIZE, sort }
    if (keyword) query.keyword = keyword
    if (communityId) query.communityId = communityId
    if (minPrice) query.minPrice = minPrice
    if (maxPrice) query.maxPrice = maxPrice
    if (layout) query.layout = layout
    if (decoration) query.decoration = decoration
    if (orientation) query.orientation = orientation
    if (houseType) query.houseType = houseType
    portalApi.houses(query).then((r) => setHouses(r.data)).catch(() => setHouses({ records: [], total: 0 }))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [params.toString()])

  const setParam = (key, value) => {
    const next = new URLSearchParams(params)
    if (value === '' || value == null) next.delete(key)
    else next.set(key, value)
    if (key !== 'pageNum') next.delete('pageNum')
    setParams(next)
  }

  /** 价格区间快捷档：min/max 一次设齐 */
  const setPriceRange = (min, max) => {
    const next = new URLSearchParams(params)
    if (min) next.set('minPrice', min)
    else next.delete('minPrice')
    if (max) next.set('maxPrice', max)
    else next.delete('maxPrice')
    next.delete('pageNum')
    setParams(next)
  }

  const quick = category === 'lease' ? QUICK_LEASE : QUICK_SELL

  return (
    <div className="mx-auto w-full max-w-[1200px] px-4 py-8">
      <div className="flex items-end justify-between">
        <div>
          <h1 className="text-2xl font-bold text-ink-1">{category === 'lease' ? '租房房源' : '二手房房源'}</h1>
          <p className="mt-1 text-xs text-ink-3">全部在租/在售真实房源 · 价格透明</p>
        </div>
        <span className="text-sm text-ink-2">共找到 {total} 套房源</span>
      </div>

      {/* 筛选卡 */}
      <div className="card mt-5 flex flex-col gap-4 p-5">
        <div className="flex flex-wrap items-center gap-3">
          <span className="text-xs font-medium text-ink-2">小区</span>
          <select className="input-box h-10 w-44 text-sm" value={communityId} onChange={(e) => setParam('communityId', e.target.value)}>
            <option value="">全部小区</option>
            {communities.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <span className="ml-2 text-xs font-medium text-ink-2">{category === 'lease' ? '租金' : '售价'}</span>
          <input className="input-box h-10 w-28 text-sm" placeholder="最低价" value={minPrice} onChange={(e) => setParam('minPrice', e.target.value)} />
          <span className="text-ink-3">—</span>
          <input className="input-box h-10 w-28 text-sm" placeholder="最高价" value={maxPrice} onChange={(e) => setParam('maxPrice', e.target.value)} />
          <div className="flex flex-wrap gap-1.5">
            {quick.map(([min, max, label]) => (
              <button key={label} type="button" onClick={() => setPriceRange(min, max)}
                className={`rounded-lg px-2.5 py-1 text-xs transition-colors ${minPrice === min && maxPrice === max ? 'bg-tint font-semibold text-navy' : 'bg-tint/60 text-steel hover:bg-tint'}`}>
                {label}
              </button>
            ))}
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          {[['户型', 'layout', LAYOUT_OPTS], ['装修', 'decoration', DECOR_OPTS], ['朝向', 'orientation', ORIENT_OPTS], ['类型', 'houseType', TYPE_OPTS]].map(([label, key, opts]) => (
            <div key={key} className="flex items-center gap-2">
              <span className="text-xs font-medium text-ink-2">{label}</span>
              <select className="input-box h-10 w-32 text-sm" value={params.get(key) || ''} onChange={(e) => setParam(key, e.target.value)}>
                {opts.map((o) => <option key={o} value={o}>{o === '' ? '不限' : o}</option>)}
              </select>
            </div>
          ))}
        </div>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <span className="text-xs font-medium text-ink-2">排序</span>
            {SORTS.map(([k, label]) => (
              <button key={k} type="button" onClick={() => setParam('sort', k === 'newest' ? '' : k)}
                className={`rounded-lg px-3 py-1.5 text-xs transition-colors ${sort === k ? 'bg-tint font-semibold text-navy' : 'border border-line bg-white text-ink-2 hover:bg-tint'}`}>
                {label}
              </button>
            ))}
          </div>
          <button type="button" className="text-xs font-medium text-steel hover:underline" onClick={() => setParams(new URLSearchParams({ category }))}>
            清空筛选条件
          </button>
        </div>
      </div>

      {/* 结果 */}
      {houses == null && <div className="py-20 text-center text-sm text-ink-3">加载中…</div>}
      {houses != null && houses.records.length === 0 && (
        <EmptyState text="没有找到符合条件的房源" hint="试试放宽筛选条件，或浏览其他类别" />
      )}
      {houses != null && houses.records.length > 0 && (
        <>
          <div className="mt-6 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
            {houses.records.map((h) => <HouseCard key={h.id} house={h} />)}
          </div>
          <div className="mt-8">
            <Pagination current={pageNum} total={total} pageSize={PAGE_SIZE} onChange={(p) => setParam('pageNum', String(p))} />
          </div>
        </>
      )}
    </div>
  )
}