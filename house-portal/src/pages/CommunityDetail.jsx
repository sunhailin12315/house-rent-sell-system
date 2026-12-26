import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { portalApi } from '../api/portal'
import HouseCard from '../components/HouseCard'
import Pagination from '../components/Pagination'
import EmptyState from '../components/EmptyState'

const PAGE_SIZE = 8

/** 小区详情：信息头卡 + 该小区在架房源（租/售 Tab + 分页） */
export default function CommunityDetail() {
  const { id } = useParams()
  const [community, setCommunity] = useState(null)
  const [category, setCategory] = useState('lease')
  const [pageNum, setPageNum] = useState(1)
  const [houses, setHouses] = useState(null)

  useEffect(() => {
    portalApi.community(id).then((r) => setCommunity(r.data)).catch(() => setCommunity(null))
  }, [id])

  useEffect(() => {
    setHouses(null)
    setPageNum(1)
  }, [category])

  useEffect(() => {
    if (!community) return
    setHouses(null)
    portalApi.houses({ category, communityId: id, pageNum, pageSize: PAGE_SIZE })
      .then((r) => setHouses(r.data))
      .catch(() => setHouses({ records: [], total: 0 }))
  }, [community, category, pageNum, id])

  if (!community) return <div className="py-24 text-center text-sm text-ink-3">加载中…</div>

  const facilities = (community.facility || '').split(/[/、,，]/).filter(Boolean)

  return (
    <div className="mx-auto w-full max-w-[1200px] px-4 py-8">
      <div className="flex items-center gap-2 text-xs text-ink-3">
        <Link to="/" className="hover:text-navy">首页</Link><span>/</span>
        <Link to="/communities" className="hover:text-navy">小区大全</Link><span>/</span>
        <span className="font-medium text-ink-2">{community.name}</span>
      </div>

      <div className="card mt-4 overflow-hidden">
        <div className="flex h-36 items-end bg-gradient-to-br from-navy to-steel p-6">
          <div>
            <div className="text-2xl font-bold text-white">{community.name}</div>
            <div className="mt-1 text-xs text-[#C6D4E2]">{community.address}</div>
          </div>
        </div>
        <div className="grid gap-4 p-6 sm:grid-cols-2 lg:grid-cols-4">
          {[
            ['所属区域', community.region],
            ['建成年份', community.buildYear ? `${community.buildYear}年` : '—'],
            ['楼栋/户数', community.totalBuildings ? `${community.totalBuildings}栋 · ${community.totalHouseholds}户` : '—'],
            ['物业公司', community.propertyCompany || '—']
          ].map(([k, v]) => (
            <div key={k}>
              <div className="text-xs text-ink-3">{k}</div>
              <div className="mt-1 text-sm font-medium text-ink-1">{v}</div>
            </div>
          ))}
        </div>
        {facilities.length > 0 && (
          <div className="border-t border-line px-6 py-4">
            <span className="text-xs text-ink-3">配套设施：</span>
            <span className="ml-2 inline-flex flex-wrap gap-1.5 align-middle">
              {facilities.map((f) => <span key={f} className="pill">{f}</span>)}
            </span>
          </div>
        )}
        {community.description && (
          <div className="border-t border-line px-6 py-4 text-sm leading-6 text-ink-2">{community.description}</div>
        )}
      </div>

      <div className="mt-8 flex items-center justify-between">
        <div className="flex gap-2">
          {[['lease', '在租房源'], ['sell', '在售房源']].map(([k, label]) => (
            <button key={k} type="button" onClick={() => setCategory(k)}
              className={`rounded-lg px-4 py-2 text-sm transition-colors ${category === k ? 'bg-navy font-semibold text-white' : 'bg-white text-ink-2 border border-line hover:bg-tint'}`}>
              {label}
            </button>
          ))}
        </div>
        <span className="text-sm text-ink-2">{houses ? `共 ${houses.total} 套` : ''}</span>
      </div>

      {houses == null && <div className="py-16 text-center text-sm text-ink-3">加载中…</div>}
      {houses != null && houses.records.length === 0 && <EmptyState text="该小区暂无在架房源" hint="看看其他小区吧" />}
      {houses != null && houses.records.length > 0 && (
        <>
          <div className="mt-5 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
            {houses.records.map((h) => <HouseCard key={h.id} house={h} />)}
          </div>
          <div className="mt-8">
            <Pagination current={pageNum} total={houses.total} pageSize={PAGE_SIZE} onChange={setPageNum} />
          </div>
        </>
      )}
    </div>
  )
}