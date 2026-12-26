import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { portalApi, favoriteApi } from '../api/portal'
import { chatApi } from '../api/chat'
import { orderApi } from '../api/order'
import { useAuth } from '../context/AuthContext'
import { useLoginGate } from '../hooks/useLoginGate'
import { toast } from '../api/request'
import EmptyState from '../components/EmptyState'
import HouseCard from '../components/HouseCard'
import { toWan } from '../utils/format'

/** 房源详情：画廊 + 信息面板 + 小区卡 + 发布者卡 + 吸底操作栏 + 相似推荐 */
export default function HouseDetail() {
  const { category, id } = useParams()
  const navigate = useNavigate()
  const { isLogin, user } = useAuth()
  const gate = useLoginGate()

  const [house, setHouse] = useState(null)
  const [error, setError] = useState(false)
  const [imgIdx, setImgIdx] = useState(0)
  const [community, setCommunity] = useState(null)
  const [recs, setRecs] = useState([])
  const [fav, setFav] = useState(false)
  const [contact, setContact] = useState(null)
  const [apptOpen, setApptOpen] = useState(false)
  const [appt, setAppt] = useState({ appointTime: '', contactName: '', contactMobile: '', remark: '' })

  useEffect(() => {
    setHouse(null)
    setError(false)
    setImgIdx(0)
    portalApi.house(category, id).then((r) => {
      setHouse(r.data)
      if (r.data.communityId) {
        portalApi.community(r.data.communityId).then((c) => setCommunity(c.data)).catch(() => {})
      }
      portalApi.houses({ category, pageNum: 1, pageSize: 5 })
        .then((r) => setRecs((r.data.records || []).filter((h) => String(h.id) !== String(id)).slice(0, 4)))
        .catch(() => {})
    }).catch(() => setError(true))
  }, [category, id])

  useEffect(() => {
    if (!isLogin || !house) return
    favoriteApi.check(category, house.id).then((r) => setFav(Boolean(r.data))).catch(() => {})
    portalApi.contact(category, house.id).then((r) => setContact(r.data)).catch(() => {})
    setAppt((a) => ({ ...a, contactName: a.contactName || user?.nickName || user?.userName || '', contactMobile: a.contactMobile || user?.mobile || '' }))
  }, [isLogin, house, category, user])

  const toggleFav = () => {
    gate(() => {
      const next = !fav
      const call = next ? favoriteApi.add : favoriteApi.cancel
      call(category, id).then(() => { setFav(next); toast(next ? '已收藏' : '已取消收藏', 'ok') }).catch(() => {})
    })
  }

  /** 发起在线咨询：contact（卖方 userId）→ startConversation → 跳聊天页 */
  const startChat = () => {
    gate(async () => {
      const c = contact || (await portalApi.contact(category, id).then((r) => r.data))
      const res = await chatApi.startConversation({ target: c.sellerUserId, houseId: Number(id), houseKind: category })
      navigate(`/chat?conversationId=${res.data.id}`)
    })
  }

  const submitAppt = () => {
    if (!appt.appointTime) { toast('请选择预约看房时间'); return }
    orderApi.appointmentCreate({
      houseId: Number(id),
      houseKind: category,
      appointTime: appt.appointTime,
      contactName: appt.contactName,
      contactMobile: appt.contactMobile,
      remark: appt.remark
    }).then(() => {
      toast('预约成功，请等待经纪人确认', 'ok')
      setApptOpen(false)
    }).catch(() => {})
  }

  if (error) {
    return <div className="mx-auto max-w-[1200px] px-4 py-16"><EmptyState text="房源不存在或已下架" hint="它可能已完成交易或被房东下架" /></div>
  }
  if (!house) {
    return <div className="py-24 text-center text-sm text-ink-3">加载中…</div>
  }

  const imgs = house.imageUrls && house.imageUrls.length ? house.imageUrls : (house.imageUrl ? [house.imageUrl] : [])
  const isLease = category === 'lease'
  const priceText = isLease ? `¥${Number(house.houseMoney).toLocaleString()}/月` : `¥${toWan(house.houseMoney)}万`
  const infoPairs = [
    ['户型', house.layout], ['面积', house.houseSize != null ? `${house.houseSize}㎡` : ''],
    ['朝向', house.orientation], ['楼层', house.floor != null && house.totalFloor != null ? `${house.floor}/${house.totalFloor}层` : ''],
    ['装修', house.decoration], ['类型', house.houseType],
    [isLease ? '押金' : '首付参考', isLease && house.initMoney != null ? `¥${Number(house.initMoney).toLocaleString()}` : '—']
  ]

  return (
    <div className="pb-24">
      <div className="mx-auto w-full max-w-[1200px] px-4 py-6">
        {/* 面包屑 */}
        <div className="flex items-center gap-2 text-xs text-ink-3">
          <Link to="/" className="hover:text-navy">首页</Link><span>/</span>
          <Link to={`/houses?category=${category}`} className="hover:text-navy">{isLease ? '租房房源' : '二手房房源'}</Link><span>/</span>
          <span className="font-medium text-ink-2">{house.address}</span>
        </div>

        {/* 主区 */}
        <div className="mt-4 flex flex-col gap-6 lg:flex-row">
          <div className="w-full lg:w-[58%]">
            <div className="overflow-hidden rounded-xl bg-tint">
              {imgs.length
                ? <img src={imgs[imgIdx]} alt={house.address} className="aspect-[4/3] w-full object-cover" />
                : <div className="flex aspect-[4/3] w-full items-center justify-center text-sm text-ink-3">暂无图片</div>}
            </div>
            {imgs.length > 1 && (
              <div className="mt-3 flex gap-3">
                {imgs.map((u, i) => (
                  <button key={u} type="button" onClick={() => setImgIdx(i)}
                    className={`h-[72px] w-[100px] overflow-hidden rounded-lg ${i === imgIdx ? 'ring-2 ring-navy' : 'opacity-70 hover:opacity-100'}`}>
                    <img src={u} alt="" className="h-full w-full object-cover" />
                  </button>
                ))}
              </div>
            )}
          </div>

          <div className="flex-1">
            <h1 className="text-2xl font-bold leading-9 text-ink-1">{house.address}</h1>
            <div className="mt-3 flex items-baseline gap-1 text-price">
              <span className="text-3xl font-extrabold tabular-nums">{priceText.split('/月')[0].split('万')[0]}</span>
              <span className="text-sm font-medium">{isLease ? '/月' : '万'}</span>
            </div>
            <div className="mt-3 flex flex-wrap gap-1.5">
              {[house.decoration, house.houseType, house.orientation, house.layout].filter(Boolean).map((t) => (
                <span key={t} className="pill">{t}</span>
              ))}
            </div>
            <div className="my-4 h-px bg-line" />
            <div className="grid grid-cols-2 gap-x-8 gap-y-3.5">
              {infoPairs.filter(([, v]) => v).map(([k, v]) => (
                <div key={k} className="flex items-center gap-2.5 text-sm">
                  <span className="text-ink-3">{k}</span>
                  <span className="font-medium text-ink-1">{v}</span>
                </div>
              ))}
            </div>
            <div className="my-4 h-px bg-line" />
            <div className="text-sm font-semibold text-ink-1">房源描述</div>
            <p className="mt-2 text-sm leading-6 text-ink-2">{house.description || '房东很懒，什么都没写～'}</p>
          </div>
        </div>

        {/* 小区 + 发布者 */}
        <div className="mt-8 flex flex-col gap-5 lg:flex-row">
          {community && (
            <Link to={`/communities/${community.id}`} className="card flex flex-1 items-center gap-4 p-4 transition-all hover:shadow-lift">
              <div className="flex h-[104px] w-[140px] shrink-0 items-center justify-center rounded-lg bg-gradient-to-br from-navy to-steel">
                <svg width="32" height="32" viewBox="0 0 24 24" fill="none"><path d="M3 21h18M5 21V8l7-5 7 5v13M9 21v-4h6v4" stroke="#6FA3CC" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" /></svg>
              </div>
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <span className="text-base font-semibold text-ink-1">{community.name}</span>
                  <span className="pill">{community.region}</span>
                </div>
                <div className="mt-1 text-xs text-ink-2">
                  {community.buildYear ? `${community.buildYear}年建成` : ''}{community.totalBuildings ? ` · ${community.totalBuildings}栋` : ''}{community.totalHouseholds ? ` · ${community.totalHouseholds}户` : ''}
                </div>
                <div className="mt-2 flex flex-wrap gap-1">
                  {(community.facility || '').split(/[/、,，]/).filter(Boolean).slice(0, 3).map((f) => (
                    <span key={f} className="rounded bg-input px-1.5 py-0.5 text-xs text-ink-2">{f}</span>
                  ))}
                </div>
              </div>
            </Link>
          )}

          <div className="card flex flex-1 items-center gap-4 p-4">
            <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-tint">
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none"><circle cx="12" cy="8" r="4" fill="#3E6C9E" /><path d="M4 20c0-4 3.6-6 8-6s8 2 8 6" fill="#3E6C9E" /></svg>
            </span>
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-2">
                <span className="text-base font-semibold text-ink-1">{house.sellerName || '房东'}</span>
                <span className="pill">已认证房东</span>
              </div>
              <div className="mt-1 text-xs text-ink-3">实名认证 · 房源真实</div>
              <div className="mt-1 text-[13px] font-medium text-ink-2">
                {contact ? `联系电话 ${contact.mobile}` : `联系电话 ${house.mobileMasked || '—'}${isLogin ? '' : '（登录查看）'}`}
              </div>
            </div>
            <div className="flex shrink-0 flex-col gap-2">
              {contact && (
                <button type="button" className="btn-primary h-9 px-4 text-[13px]" onClick={() => toast(`房东电话：${contact.mobile}`, 'ok')}>
                  电话展示
                </button>
              )}
              <button type="button" className="btn-outline h-9 px-4 text-[13px]" onClick={startChat}>
                在线咨询
              </button>
            </div>
          </div>
        </div>

        {/* 相似推荐 */}
        {recs.length > 0 && (
          <div className="mt-10">
            <h2 className="text-lg font-bold text-ink-1">相似房源推荐</h2>
            <div className="mt-4 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
              {recs.map((h) => <HouseCard key={h.id} house={h} />)}
            </div>
          </div>
        )}
      </div>

      {/* 吸底操作栏 */}
      <div className="fixed inset-x-0 bottom-0 z-40 border-t border-line bg-white">
        <div className="mx-auto flex h-16 w-full max-w-[1200px] items-center justify-between px-4">
          <div className="flex items-center gap-3">
            <button type="button" onClick={toggleFav} className="flex items-center gap-1.5 text-[13px] text-ink-2 hover:text-price">
              <svg width="18" height="18" viewBox="0 0 24 24" fill={fav ? '#C2410C' : 'none'}>
                <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" stroke={fav ? '#C2410C' : '#5A6A7A'} strokeWidth="2" />
              </svg>
              {fav ? '已收藏' : '收藏'}
            </button>
            <span className="h-6 w-px bg-line" />
            <span className="text-xl font-extrabold tabular-nums text-price">{priceText.split('/月')[0].split('万')[0]}</span>
            <span className="text-xs font-medium text-price">{isLease ? '/月' : '万'}</span>
          </div>
          <div className="flex items-center gap-3">
            <button type="button" className="btn-outline h-10 px-5 text-sm" onClick={() => gate(() => setApptOpen(true))}>预约看房</button>
            <button type="button" className="btn-primary h-10 px-6 text-sm" onClick={() => gate(() => navigate(`/order/confirm?category=${category}&id=${id}`))}>立即下单</button>
          </div>
        </div>
      </div>

      {/* 预约弹窗 */}
      {apptOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4" onClick={(e) => e.target === e.currentTarget && setApptOpen(false)}>
          <div className="card w-full max-w-md p-6">
            <div className="text-lg font-bold text-ink-1">预约看房</div>
            <p className="mt-1 text-xs text-ink-3">{house.address}</p>
            <div className="mt-4 flex flex-col gap-3">
              <label className="text-xs text-ink-2">
                看房时间
                <input type="datetime-local" className="input-box mt-1" value={appt.appointTime}
                  onChange={(e) => setAppt({ ...appt, appointTime: e.target.value })} />
              </label>
              <label className="text-xs text-ink-2">
                联系人
                <input className="input-box mt-1" value={appt.contactName} placeholder="您的称呼"
                  onChange={(e) => setAppt({ ...appt, contactName: e.target.value })} />
              </label>
              <label className="text-xs text-ink-2">
                联系电话
                <input className="input-box mt-1" value={appt.contactMobile} placeholder="手机号"
                  onChange={(e) => setAppt({ ...appt, contactMobile: e.target.value })} />
              </label>
              <label className="text-xs text-ink-2">
                备注
                <textarea className="input-box mt-1 h-16 py-2" value={appt.remark} placeholder="其他要求（选填）"
                  onChange={(e) => setAppt({ ...appt, remark: e.target.value })} />
              </label>
            </div>
            <div className="mt-5 flex justify-end gap-3">
              <button type="button" className="btn-ghost h-9 px-4 text-sm" onClick={() => setApptOpen(false)}>取消</button>
              <button type="button" className="btn-primary h-9 px-5 text-sm" onClick={submitAppt}>提交预约</button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}