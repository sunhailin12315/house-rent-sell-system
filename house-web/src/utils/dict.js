/**
 * 业务状态字典（与后端 schema 注释、BusinessType 枚举保持一致）。
 * tagOf(map, key) 返回 { text, color } 供 antd Tag 渲染。
 */
export const ORDER_STATUS = {
  0: { text: '待审核', color: 'processing' },
  1: { text: '审核通过待支付', color: 'warning' },
  2: { text: '审核拒绝', color: 'error' },
  3: { text: '已支付', color: 'cyan' },
  4: { text: '已完成', color: 'success' },
  5: { text: '已取消', color: 'default' }
}

export const PAY_STATUS = {
  0: { text: '未支付', color: 'default' },
  1: { text: '已支付', color: 'success' }
}

export const LISTING_STATUS = {
  0: { text: '待审核', color: 'processing' },
  1: { text: '已上架', color: 'success' },
  2: { text: '审核拒绝', color: 'error' },
  3: { text: '已下架', color: 'default' }
}

export const LEASE_TYPE = {
  0: { text: '出租中', color: 'blue' },
  1: { text: '已租', color: 'default' }
}

export const SELL_TYPE = {
  0: { text: '待售', color: 'blue' },
  1: { text: '已售', color: 'default' }
}

export const APPOINTMENT_STATUS = {
  0: { text: '待处理', color: 'processing' },
  1: { text: '已确认', color: 'warning' },
  2: { text: '已完成', color: 'success' },
  3: { text: '已取消', color: 'default' }
}

export const USER_STATUS = {
  0: { text: '正常', color: 'success' },
  1: { text: '停用', color: 'error' }
}

export const USER_TYPE = {
  ADMIN: { text: '管理员', color: 'red' },
  AGENT: { text: '经纪人', color: 'blue' },
  OWNER: { text: '房主', color: 'purple' },
  MEMBER: { text: '会员', color: 'green' }
}

export const BUSINESS_TYPE = {
  OTHER: '其它', INSERT: '新增', UPDATE: '修改', DELETE: '删除', GRANT: '权限授权',
  EXPORT: '导出', IMPORT: '导入', AUDIT: '审核', PAY: '支付', LOGIN: '登录',
  LOGOUT: '登出', REGISTER: '注册', UPDATE_PWD: '修改密码', RESET_PWD: '重置密码'
}

export const HOUSE_TYPES = ['住宅', '公寓', '别墅', '平房', '商铺', '写字楼']
export const DECORATIONS = ['毛坯', '简装', '精装', '豪装']
export const ORIENTATIONS = ['东', '南', '西', '北', '东南', '东北', '西南', '西北', '东西', '南北']

export function tagOf(map, key) {
  return map[key] || { text: key ?? '-', color: 'default' }
}