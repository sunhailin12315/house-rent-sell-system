import { Link } from 'react-router-dom'
import { favoriteApi } from '../api/portal'
import { useAuth } from '../context/AuthContext'
import { useLoginGate } from '../hooks/useLoginGate'
import { toast } from '../api/request'
import { toWan } from '../utils/format'
import { isInvalidHouse } from '../utils/constants'
import { useEffect, useState } from 'react'

/**
 * 房源卡片（全站复用）：4:3 主图 + 租/售角标 + 收藏心形 + 焦糖价格 + 地址标题 + meta + 小区名 + 标签。
 * prop: house（PortalHouseVo）、showFav（是否显示收藏心形，默认 true）、invalid（收藏失效置灰样式）
 */
export default function HouseCard({ house, showFav = true, invalid = false }) {
  const { isLogin } = useAuth()
  const gate = useLoginGate()
  const [fav, setFav] = useState(false)

  useEffect(() => {
    if (!isLogin || !showFav) return
    let on = false
    favoriteApi.check(house.category, house.id)
      .then((res) => { on = true; setFav(Boolean(res.data)) })
      .catch(() => { on = false })
    return () => { on = false }
  }, [isLogin, house.id, house.category, showFav])

  const toggleFav = (e) => {
    e.preventDefault()
    e.stopPropagation()
    gate(() => {
      const next = !fav
      const call = next ? favoriteApi.add : favoriteApi.cancel
      call(house.category, house.id)
        .then(() => { setFav(next); toast(next ? '已收藏' : '已取消收藏', 'ok') })
        .catch(() => {})
    })
  }

  const price = house.category === 'lease'
    ? <>¥{Number(house.houseMoney).toLocaleString()}<span className="text-xs font-normal">/月</span></>
    : <>¥{toWan(house.houseMoney)}<span className="text-xs font-normal">万</span></>

  const meta = [
    house.houseSize != null ? `${house.houseSize}㎡` : '',
    house.orientation || '',
    house.floor != null && house.totalFloor != null ? `${house.floor}/${house.totalFloor}层` : '',
    house.decoration || ''
  ].filter(Boolean).join(' · ')

  const tags = [house.decoration, house.houseType, house.layout].filter(Boolean).slice(0, 3)

  return (
    <Link
      to={`/houses/${house.category}/${house.id}`}
      className={`card block overflow-hidden transition-all hover:-translate-y-0.5 hover:shadow-lift ${invalid ? 'opacity-60 grayscale' : ''}`}
    >
      <div className="relative aspect-[4/3] w-full bg-tint">
        {house.imageUrl
          ? <img src={house.imageUrl} alt={house.address} loading="lazy" className="h-full w-full object-cover" />
          : <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-tint to-white text-ink-3 text-xs">暂无图片</div>}
        <span className={`absolute left-2 top-2 rounded-md px-1.5 py-0.5 text-xs font-medium text-white ${house.category === 'lease' ? 'bg-navy' : 'bg-steel'}`}>
          {house.category === 'lease' ? '租' : '售'}
        </span>
        {invalid && (
          <span className="absolute right-2 bottom-2 rounded-md bg-gray-700/80 px-1.5 py-0.5 text-xs text-white">已失效</span>
        )}
        {showFav && (
          <button
            type="button"
            onClick={toggleFav}
            aria-label="收藏"
            className="absolute right-2 top-2 flex h-7 w-7 items-center justify-center rounded-full bg-white/90 shadow transition-transform hover:scale-110"
          >
            <svg width="15" height="15" viewBox="0 0 24 24" fill={fav ? '#C2410C' : 'none'} xmlns="http://www.w3.org/2000/svg">
              <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z" stroke={fav ? '#C2410C' : '#5A6A7A'} strokeWidth="2" fill={fav ? '#C2410C' : 'none'} />
            </svg>
          </button>
        )}
      </div>
      <div className="p-3.5">
        <div className="flex items-baseline gap-1 text-price">
          <span className="text-xl font-extrabold tabular-nums">{price}</span>
        </div>
        <div className="mt-1 truncate text-[15px] font-medium text-ink-1">{house.address}</div>
        <div className="mt-1 truncate text-xs text-ink-2">{meta}</div>
        <div className="mt-1 truncate text-xs font-medium text-steel">{house.communityName}</div>
        <div className="mt-2 flex flex-wrap gap-1">
          {tags.map((t) => <span key={t} className="pill">{t}</span>)}
        </div>
      </div>
    </Link>
  )
}