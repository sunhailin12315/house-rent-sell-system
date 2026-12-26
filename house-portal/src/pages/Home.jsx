import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { portalApi } from '../api/portal'
import HouseCard from '../components/HouseCard'
import CommunityCard from '../components/CommunityCard'

const STEPS = [
  ['1', '找好房', '搜索筛选心仪房源'],
  ['2', '在线下单', '提交租赁或购买订单'],
  ['3', '卖方审核', '房东或经纪人确认订单'],
  ['4', '模拟支付', '支付宝 / 微信渠道体验'],
  ['5', '交易完成', '全程状态跟踪']
]

const HOT = ['浑南区', '精装两居', '近地铁', '南北通透']

/** 门户首页：Hero 搜索 + 数据条 + 精选好房 + 热门小区 + 交易流程 */
export default function Home() {
  const navigate = useNavigate()
  const [stats, setStats] = useState(null)
  const [category, setCategory] = useState('lease')
  const [houses, setHouses] = useState([])
  const [communities, setCommunities] = useState([])
  const [kw, setKw] = useState('')
  const [commId, setCommId] = useState('')

  useEffect(() => {
    portalApi.stats().then((r) => setStats(r.data)).catch(() => {})
    portalApi.communities({ pageNum: 1, pageSize: 50 }).then((r) => setCommunities(r.data.records || [])).catch(() => {})
  }, [])

  useEffect(() => {
    portalApi.houses({ category, pageNum: 1, pageSize: 8 })
      .then((r) => setHouses(r.data.records || []))
      .catch(() => {})
  }, [category])

  const doSearch = (overrides = {}) => {
    const params = new URLSearchParams()
    params.set('category', overrides.category ?? category)
    const keyword = overrides.keyword ?? kw
    const communityId = overrides.communityId ?? commId
    if (keyword && keyword.trim()) params.set('keyword', keyword.trim())
    if (communityId) params.set('communityId', communityId)
    navigate(`/houses?${params.toString()}`)
  }

  const statItems = [
    [stats?.sellAvailable, '在售房源', '套'],
    [stats?.leaseAvailable, '在租房源', '套'],
    [stats?.communityCount, '覆盖小区', '个'],
    [stats?.paidOrderCount, '累计成交', '单']
  ]

  return (
    <div>
      {/* Hero */}
      <section className="bg-gradient-to-b from-tint to-page">
        <div className="mx-auto flex w-full max-w-[1200px] flex-col items-center gap-6 px-4 py-16">
          <h1 className="text-center text-4xl font-bold text-ink-1">
            找到属于你的<span className="text-steel">理想家</span>
          </h1>
          <p className="text-center text-base text-ink-2">海量真实房源 · 在线下单 · 全流程透明可查</p>

          <div className="card w-full max-w-3xl p-5">
            <div className="flex gap-2">
              {[['lease', '租房'], ['sell', '二手房']].map(([k, label]) => (
                <button key={k} type="button" onClick={() => setCategory(k)}
                  className={`rounded-lg px-4 py-2 text-sm transition-colors ${category === k ? 'bg-tint font-semibold text-navy' : 'text-ink-2 hover:bg-input'}`}>
                  {label}
                </button>
              ))}
            </div>
            <div className="mt-4 flex flex-col gap-3 sm:flex-row">
              <input className="input-box flex-1" placeholder="输入小区名或位置，如：万科城市花园"
                value={kw} onChange={(e) => setKw(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && doSearch()} />
              <select className="input-box w-full sm:w-44" value={commId} onChange={(e) => setCommId(e.target.value)}>
                <option value="">全部小区</option>
                {communities.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
              <button type="button" className="btn-primary h-11 px-7 text-[15px]" onClick={() => doSearch()}>搜索</button>
            </div>
            <div className="mt-3 flex flex-wrap items-center gap-2">
              <span className="text-xs text-ink-3">热门搜索：</span>
              {HOT.map((h) => (
                <button key={h} type="button" onClick={() => doSearch({ keyword: h })}
                  className="pill hover:bg-steel hover:text-white">{h}</button>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* 数据条 */}
      <section className="mx-auto w-full max-w-[1200px] px-4">
        <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
          {statItems.map(([v, label, unit]) => (
            <div key={label} className="card p-5 text-center">
              <div className="text-3xl font-extrabold tabular-nums text-navy">
                {v == null ? '—' : v.toLocaleString()}<span className="ml-1 text-xs font-normal text-ink-2">{unit}</span>
              </div>
              <div className="mt-1 text-xs text-ink-2">{label}</div>
            </div>
          ))}
        </div>
      </section>

      {/* 精选好房 */}
      <section className="mx-auto w-full max-w-[1200px] px-4 py-12">
        <div className="flex items-end justify-between">
          <div>
            <h2 className="text-2xl font-bold text-ink-1">精选好房</h2>
            <p className="mt-1 text-xs text-ink-3">每周更新 · 真实在架房源</p>
          </div>
          <div className="flex items-center gap-3">
            {[['lease', '租房'], ['sell', '二手房']].map(([k, label]) => (
              <button key={k} type="button" onClick={() => setCategory(k)}
                className={`rounded-lg px-3 py-1.5 text-xs transition-colors ${category === k ? 'bg-tint font-semibold text-navy' : 'bg-white text-ink-2 border border-line'}`}>
                {label}
              </button>
            ))}
            <Link to={`/houses?category=${category}`} className="text-sm font-medium text-steel hover:underline">查看全部</Link>
          </div>
        </div>
        <div className="mt-6 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {houses.map((h) => <HouseCard key={h.id} house={h} />)}
        </div>
      </section>

      {/* 热门小区 */}
      <section className="mx-auto w-full max-w-[1200px] px-4 pb-12">
        <div className="flex items-end justify-between">
          <div>
            <h2 className="text-2xl font-bold text-ink-1">热门小区</h2>
            <p className="mt-1 text-xs text-ink-3">配套成熟的精选社区</p>
          </div>
          <Link to="/communities" className="text-sm font-medium text-steel hover:underline">查看全部小区</Link>
        </div>
        <div className="mt-6 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {communities.slice(0, 3).map((c) => <CommunityCard key={c.id} community={c} />)}
        </div>
      </section>

      {/* 交易流程 */}
      <section className="mx-auto w-full max-w-[1200px] px-4 pb-16">
        <div className="card p-10">
          <h2 className="text-center text-2xl font-bold text-ink-1">透明交易流程</h2>
          <p className="mt-2 text-center text-xs text-ink-3">从找房到完成交易，每一步状态可查</p>
          <div className="mt-10 flex flex-col justify-between gap-8 md:flex-row">
            {STEPS.map(([n, label, desc]) => (
              <div key={n} className="flex flex-1 flex-col items-center gap-2.5 text-center">
                <span className="flex h-12 w-12 items-center justify-center rounded-full bg-tint text-lg font-semibold text-navy">{n}</span>
                <span className="text-[15px] font-medium text-ink-1">{label}</span>
                <span className="text-xs text-ink-3">{desc}</span>
              </div>
            ))}
          </div>
        </div>
      </section>
    </div>
  )
}