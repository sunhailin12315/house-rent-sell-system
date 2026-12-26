import { Link } from 'react-router-dom'

/** 404 */
export default function NotFound() {
  return (
    <div className="flex min-h-[60vh] flex-col items-center justify-center px-4">
      <div className="text-6xl font-extrabold text-tint">404</div>
      <div className="mt-3 text-base text-ink-2">页面走丢了</div>
      <div className="mt-6 flex gap-3">
        <Link to="/" className="btn-primary h-10 px-6 text-sm">回首页</Link>
        <Link to="/houses?category=lease" className="btn-outline h-10 px-6 text-sm">去找房</Link>
      </div>
    </div>
  )
}