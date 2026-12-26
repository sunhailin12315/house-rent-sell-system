/** 状态枚举与展示映射（对齐 docs/portal-design.md 附录 A；全站统一，勿散落硬编码） */

/** 订单状态（租/售同）：0待审核 1审核通过待支付 2审核拒绝 3已支付 4已完成 5已取消 */
export const ORDER_STATUS = {
  0: { text: '待审核', cls: 'bg-[#FBF0DC] text-[#B45309]' },
  1: { text: '待支付', cls: 'bg-tint text-[#2563EB]' },
  2: { text: '已拒绝', cls: 'bg-red-50 text-red-600' },
  3: { text: '已支付', cls: 'bg-tint text-navy' },
  4: { text: '已完成', cls: 'bg-tint text-steel' },
  5: { text: '已取消', cls: 'bg-gray-100 text-ink-3' }
}

/** 预约状态：0待处理 1已确认 2已完成 3已取消 */
export const APPOINTMENT_STATUS = {
  0: { text: '待处理', cls: 'bg-[#FBF0DC] text-[#B45309]' },
  1: { text: '已确认', cls: 'bg-tint text-navy' },
  2: { text: '已完成', cls: 'bg-tint text-steel' },
  3: { text: '已取消', cls: 'bg-gray-100 text-ink-3' }
}

/** 收藏卡失效判定：已下架(status!=1) 或 已租/已售(type!=0) */
export function isInvalidHouse(vo) {
  return vo.status !== 1 || vo.type !== 0
}

export const TOKEN_KEY = 'portal-token'