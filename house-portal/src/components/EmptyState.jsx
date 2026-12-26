/** 空状态：插画位 + 主文案 + 辅助文案 */
export default function EmptyState({ text = '暂无数据', hint }) {
  return (
    <div className="flex flex-col items-center justify-center py-16">
      <svg width="56" height="56" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
        <path d="M4 7h16v13H4V7zM4 7l2-3h12l2 3M9 12h6" stroke="#93A0AE" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      <div className="mt-3 text-sm text-ink-2">{text}</div>
      {hint && <div className="mt-1 text-xs text-ink-3">{hint}</div>}
    </div>
  )
}