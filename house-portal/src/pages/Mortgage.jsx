import { useMemo, useState } from 'react'

/** 等额本息：月供 = P·r·(1+r)^n / ((1+r)^n − 1)；等额本金：月本金 = P/n，利息逐月递减 */
function amortize(principal, years, ratePercent, method) {
  const P = principal * 10000
  const n = Math.round(years * 12)
  const r = ratePercent / 100 / 12
  const rows = []
  let balance = P
  let totalInterest = 0
  if (n <= 0 || r < 0) return { rows, totalInterest: 0, firstPayment: 0, totalPayment: 0 }

  if (method === 'equalPayment') {
    const factor = Math.pow(1 + r, n)
    const m = r === 0 ? P / n : (P * r * factor) / (factor - 1)
    for (let i = 1; i <= n; i++) {
      const interest = balance * r
      const principalPart = m - interest
      balance -= principalPart
      totalInterest += interest
      rows.push({ month: i, payment: m, principal: principalPart, interest, balance: Math.max(balance, 0) })
    }
  } else {
    const principalPart = P / n
    for (let i = 1; i <= n; i++) {
      const interest = balance * r
      const payment = principalPart + interest
      balance -= principalPart
      totalInterest += interest
      rows.push({ month: i, payment, principal: principalPart, interest, balance: Math.max(balance, 0) })
    }
  }
  const firstPayment = rows[0]?.payment || 0
  return { rows, totalInterest, firstPayment, totalPayment: P + totalInterest }
}

const fmt = (v) => Number(v).toLocaleString('zh-CN', { maximumFractionDigits: 2 })

/** 房贷计算器：等额本息/等额本金 + 完整分期表（纯前端，与后台同逻辑） */
export default function Mortgage() {
  const [principal, setPrincipal] = useState(100)
  const [years, setYears] = useState(20)
  const [rate, setRate] = useState(3.1)
  const [method, setMethod] = useState('equalPayment')
  const [tablePage, setTablePage] = useState(1)
  const PAGE = 12

  const result = useMemo(() => amortize(principal, years, rate, method), [principal, years, rate, method])

  const pages = Math.max(1, Math.ceil(result.rows.length / PAGE))
  const page = Math.min(tablePage, pages)
  const visible = result.rows.slice((page - 1) * PAGE, page * PAGE)

  return (
    <div className="mx-auto w-full max-w-[1000px] px-4 py-8">
      <h1 className="text-2xl font-bold text-ink-1">房贷计算器</h1>
      <p className="mt-1 text-xs text-ink-3">等额本息 / 等额本金 · 纯前端计算 · 结果仅供参考</p>

      <div className="card mt-5 p-6">
        <div className="grid gap-5 sm:grid-cols-3">
          <label className="text-xs text-ink-2">
            贷款金额（万元）
            <input type="number" min="1" className="input-box mt-1" value={principal}
              onChange={(e) => { setPrincipal(Number(e.target.value) || 0); setTablePage(1) }} />
          </label>
          <label className="text-xs text-ink-2">
            贷款年限（年）
            <input type="number" min="1" max="30" className="input-box mt-1" value={years}
              onChange={(e) => { setYears(Number(e.target.value) || 0); setTablePage(1) }} />
          </label>
          <label className="text-xs text-ink-2">
            年利率（%）
            <input type="number" step="0.01" min="0" className="input-box mt-1" value={rate}
              onChange={(e) => { setRate(Number(e.target.value) || 0); setTablePage(1) }} />
          </label>
        </div>
        <div className="mt-4 flex gap-2">
          {[['equalPayment', '等额本息'], ['equalPrincipal', '等额本金']].map(([k, label]) => (
            <button key={k} type="button" onClick={() => { setMethod(k); setTablePage(1) }}
              className={`rounded-lg px-4 py-2 text-sm transition-colors ${method === k ? 'bg-navy font-semibold text-white' : 'border border-line bg-white text-ink-2 hover:bg-tint'}`}>
              {label}
            </button>
          ))}
        </div>
      </div>

      <div className="mt-5 grid gap-4 sm:grid-cols-3">
        {[
          ['首月月供', `¥${fmt(result.firstPayment)}`],
          ['利息总额', `¥${fmt(result.totalInterest)}`],
          ['还款总额', `¥${fmt(result.totalPayment)}`]
        ].map(([k, v]) => (
          <div key={k} className="card p-5 text-center">
            <div className="text-xs text-ink-2">{k}</div>
            <div className="mt-1.5 text-xl font-extrabold tabular-nums text-navy">{v}</div>
          </div>
        ))}
      </div>

      <div className="card mt-5 overflow-hidden">
        <div className="flex items-center justify-between border-b border-line px-5 py-3">
          <span className="text-sm font-semibold text-ink-1">分期表（前 {Math.min(PAGE, result.rows.length)} / {result.rows.length} 期）</span>
          <div className="flex gap-1.5">
            <button type="button" disabled={page <= 1} onClick={() => setTablePage(page - 1)}
              className="h-7 w-7 rounded-md bg-white text-ink-2 disabled:opacity-40 hover:bg-tint">‹</button>
            <span className="flex h-7 items-center px-1 text-xs text-ink-2">{page}/{pages}</span>
            <button type="button" disabled={page >= pages} onClick={() => setTablePage(page + 1)}
              className="h-7 w-7 rounded-md bg-white text-ink-2 disabled:opacity-40 hover:bg-tint">›</button>
          </div>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-xs">
            <thead>
              <tr className="bg-input text-ink-2">
                <th className="px-4 py-2.5 text-left font-medium">期数</th>
                <th className="px-4 py-2.5 text-right font-medium">月供（元）</th>
                <th className="px-4 py-2.5 text-right font-medium">本金（元）</th>
                <th className="px-4 py-2.5 text-right font-medium">利息（元）</th>
                <th className="px-4 py-2.5 text-right font-medium">剩余本金（元）</th>
              </tr>
            </thead>
            <tbody>
              {visible.map((row) => (
                <tr key={row.month} className="border-t border-line text-ink-1">
                  <td className="px-4 py-2">{row.month}</td>
                  <td className="px-4 py-2 text-right tabular-nums">{fmt(row.payment)}</td>
                  <td className="px-4 py-2 text-right tabular-nums">{fmt(row.principal)}</td>
                  <td className="px-4 py-2 text-right tabular-nums">{fmt(row.interest)}</td>
                  <td className="px-4 py-2 text-right tabular-nums">{fmt(row.balance)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}