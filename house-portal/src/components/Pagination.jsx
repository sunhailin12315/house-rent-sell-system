/** 分页器：prev + 页码窗口 + next（与门户设计稿一致：藏青当前页） */
export default function Pagination({ current = 1, total = 0, pageSize = 8, onChange }) {
  const pages = Math.max(1, Math.ceil(total / pageSize))
  if (pages <= 1) return null

  const nums = []
  const windowSize = 5
  let start = Math.max(1, current - Math.floor(windowSize / 2))
  const end = Math.min(pages, start + windowSize - 1)
  start = Math.max(1, end - windowSize + 1)
  for (let i = start; i <= end; i++) nums.push(i)

  const btn = 'flex h-8 w-8 items-center justify-center rounded-lg text-sm transition-colors'
  return (
    <div className="flex items-center justify-center gap-2">
      <button type="button" disabled={current <= 1} onClick={() => onChange(current - 1)}
        className={`${btn} bg-white text-ink-2 disabled:opacity-40 hover:bg-tint`}>‹</button>
      {nums.map((n) => (
        <button key={n} type="button" onClick={() => onChange(n)}
          className={`${btn} ${n === current ? 'bg-navy text-white font-semibold' : 'bg-white text-ink-2 hover:bg-tint'}`}>
          {n}
        </button>
      ))}
      <button type="button" disabled={current >= pages} onClick={() => onChange(current + 1)}
        className={`${btn} bg-white text-ink-2 disabled:opacity-40 hover:bg-tint`}>›</button>
    </div>
  )
}