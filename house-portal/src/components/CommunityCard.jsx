import { Link } from 'react-router-dom'

/**
 * 小区卡片：渐变占位头（后端无小区图字段）+ 名称/区域 pill + 建成年代栋数户数 + 配套标签 + 在租在售。
 * prop: community（Community 实体）、leaseCount/sellCount（可选，首页数据）
 */
export default function CommunityCard({ community, leaseCount, sellCount }) {
  const facilities = (community.facility || '').split(/[/、,，]/).filter(Boolean).slice(0, 3)
  return (
    <Link to={`/communities/${community.id}`} className="card block overflow-hidden transition-all hover:-translate-y-0.5 hover:shadow-lift">
      <div className="flex h-28 w-full items-center justify-center bg-gradient-to-br from-navy to-steel">
        <svg width="40" height="40" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M3 21h18M5 21V8l7-5 7 5v13M9 21v-4h6v4" stroke="#6FA3CC" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" />
          <path d="M9 11h.01M12 11h.01M15 11h.01" stroke="#6FA3CC" strokeWidth="2" strokeLinecap="round" />
        </svg>
      </div>
      <div className="p-4">
        <div className="flex items-center justify-between">
          <span className="text-base font-semibold text-ink-1">{community.name}</span>
          <span className="pill">{community.region}</span>
        </div>
        <div className="mt-1.5 text-xs text-ink-2">
          {community.buildYear ? `${community.buildYear}年建成` : ''}
          {community.totalBuildings ? ` · ${community.totalBuildings}栋` : ''}
          {community.totalHouseholds ? ` · ${community.totalHouseholds}户` : ''}
        </div>
        <div className="mt-2 flex flex-wrap gap-1">
          {facilities.map((f) => <span key={f} className="rounded bg-input px-1.5 py-0.5 text-xs text-ink-2">{f}</span>)}
        </div>
        {(leaseCount != null || sellCount != null) && (
          <div className="mt-2 text-xs font-medium text-steel">
            {leaseCount != null ? `在租 ${leaseCount} 套` : ''}
            {leaseCount != null && sellCount != null ? ' · ' : ''}
            {sellCount != null ? `在售 ${sellCount} 套` : ''}
          </div>
        )}
      </div>
    </Link>
  )
}