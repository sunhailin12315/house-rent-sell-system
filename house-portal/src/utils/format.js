import dayjs from 'dayjs'

/** 售房价格：元 → 万（整万不带小数） */
export function toWan(v) {
  if (v == null) return ''
  const wan = v / 10000
  return wan % 1 === 0 ? String(wan) : wan.toFixed(1)
}

/** 时间格式化 */
export function fmtTime(v, fmt = 'YYYY-MM-DD HH:mm') {
  return v ? dayjs(v).format(fmt) : ''
}

export function fmtDate(v) {
  return v ? dayjs(v).format('YYYY-MM-DD') : ''
}

/** 手机号脱敏展示兜底（后端公开接口已脱敏，此处仅防御） */
export function maskMobile(m) {
  if (!m) return ''
  const s = String(m)
  if (s.length < 7) return '****'
  return s.slice(0, 3) + '****' + s.slice(-4)
}