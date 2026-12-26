import { ORDER_STATUS, APPOINTMENT_STATUS } from '../utils/constants'

/** 订单状态徽章（色映射见 constants.js） */
export function OrderStatusBadge({ status }) {
  const s = ORDER_STATUS[status] || { text: String(status), cls: 'bg-gray-100 text-ink-3' }
  return <span className={`rounded-md px-2 py-0.5 text-xs font-medium ${s.cls}`}>{s.text}</span>
}

/** 预约状态徽章 */
export function AppointmentStatusBadge({ status }) {
  const s = APPOINTMENT_STATUS[status] || { text: String(status), cls: 'bg-gray-100 text-ink-3' }
  return <span className={`rounded-md px-2 py-0.5 text-xs font-medium ${s.cls}`}>{s.text}</span>
}