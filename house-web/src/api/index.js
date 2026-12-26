import request, { download } from './request'

// 通用上传/下载工具透出（各业务模块按需引用）
export { uploadFile, download } from './request'

// ---------------- 认证 ----------------
export const authApi = {
  login: (data) => request.post('/login', data),
  register: (data) => request.post('/register', data),
  logout: () => request.post('/logout'),
  getInfo: () => request.get('/getInfo'),
  getRouters: () => request.get('/getRouters')
}

// ---------------- 系统：用户 ----------------
export const userApi = {
  list: (params) => request.get('/system/user/list', { params }),
  get: (id) => request.get(`/system/user/${id}`),
  add: (data) => request.post('/system/user', data),
  edit: (data) => request.put('/system/user', data),
  remove: (ids) => request.delete(`/system/user/${ids.join(',')}`),
  resetPwd: (data) => request.put('/system/user/resetPwd', data),
  changeStatus: (data) => request.put('/system/user/changeStatus', data),
  exportExcel: (params) => download('/system/user/export', params, '用户数据.xlsx'),
  importExcel: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post('/system/user/import', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  // 个人中心
  profile: () => request.get('/system/user/profile'),
  updateProfile: (data) => request.put('/system/user/profile', data),
  updatePwd: (data) => request.put('/system/user/profile/updatePwd', data)
}

// ---------------- 系统：角色 ----------------
export const roleApi = {
  list: (params) => request.get('/system/role/list', { params }),
  all: () => request.get('/system/role/all'),
  get: (id) => request.get(`/system/role/${id}`),
  add: (data) => request.post('/system/role', data),
  edit: (data) => request.put('/system/role', data),
  remove: (ids) => request.delete(`/system/role/${ids.join(',')}`),
  menuIds: (roleId) => request.get(`/system/role/menuIds/${roleId}`),
  assignMenus: (data) => request.put('/system/role/menus', data)
}

// ---------------- 系统：菜单 ----------------
export const menuApi = {
  list: (params) => request.get('/system/menu/list', { params }),
  treeselect: () => request.get('/system/menu/treeselect'),
  get: (id) => request.get(`/system/menu/${id}`),
  add: (data) => request.post('/system/menu', data),
  edit: (data) => request.put('/system/menu', data),
  remove: (id) => request.delete(`/system/menu/${id}`)
}

// ---------------- 系统：操作日志 ----------------
export const logApi = {
  list: (params) => request.get('/system/operlog/list', { params }),
  remove: (ids) => request.delete(`/system/operlog/${ids.join(',')}`),
  exportExcel: (params) => download('/system/operlog/export', params, '操作日志.xlsx')
}

// ---------------- 小区 ----------------
export const communityApi = {
  list: (params) => request.get('/community/list', { params }),
  all: () => request.get('/community/all'),
  get: (id) => request.get(`/community/${id}`),
  add: (data) => request.post('/community', data),
  edit: (data) => request.put('/community', data),
  remove: (ids) => request.delete(`/community/${ids.join(',')}`)
}

export const buildingApi = {
  list: (params) => request.get('/community/building/list', { params }),
  byCommunity: (communityId) => request.get(`/community/building/listByCommunity/${communityId}`),
  get: (id) => request.get(`/community/building/${id}`),
  add: (data) => request.post('/community/building', data),
  edit: (data) => request.put('/community/building', data),
  remove: (ids) => request.delete(`/community/building/${ids.join(',')}`)
}

// ---------------- 房源 ----------------
export const leaseApi = {
  list: (params) => request.get('/listing/lease/list', { params }),
  get: (id) => request.get(`/listing/lease/${id}`),
  add: (data) => request.post('/listing/lease', data),
  edit: (data) => request.put('/listing/lease', data),
  remove: (ids) => request.delete(`/listing/lease/${ids.join(',')}`),
  changeStatus: (data) => request.put('/listing/lease/changeStatus', data),
  exportExcel: (params) => download('/listing/lease/export', params, '租房房源.xlsx'),
  importExcel: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post('/listing/lease/import', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  images: (houseId) => request.get('/listing/lease/images', { params: { houseId } }),
  saveImages: (data) => request.post('/listing/lease/images', data),
  deleteImage: (id) => request.delete(`/listing/lease/images/${id}`)
}

export const sellApi = {
  list: (params) => request.get('/listing/sell/list', { params }),
  get: (id) => request.get(`/listing/sell/${id}`),
  add: (data) => request.post('/listing/sell', data),
  edit: (data) => request.put('/listing/sell', data),
  remove: (ids) => request.delete(`/listing/sell/${ids.join(',')}`),
  exportExcel: (params) => download('/listing/sell/export', params, '售房房源.xlsx'),
  importExcel: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post('/listing/sell/import', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  images: (houseId) => request.get('/listing/sell/images', { params: { houseId } }),
  saveImages: (data) => request.post('/listing/sell/images', data),
  deleteImage: (id) => request.delete(`/listing/sell/images/${id}`)
}

// ---------------- 订单 ----------------
export const leaseOrderApi = {
  list: (params) => request.get('/order/lease/list', { params }),
  get: (id) => request.get(`/order/lease/${id}`),
  add: (data) => request.post('/order/lease', data),
  audit: (data) => request.put('/order/lease/audit', data),
  pay: (id) => request.put(`/order/lease/pay/${id}`),
  cancel: (id) => request.put(`/order/lease/cancel/${id}`),
  complete: (id) => request.put(`/order/lease/complete/${id}`),
  remove: (ids) => request.delete(`/order/lease/${ids.join(',')}`),
  exportExcel: (params) => download('/order/lease/export', params, '租房订单.xlsx')
}

export const sellOrderApi = {
  list: (params) => request.get('/order/sell/list', { params }),
  get: (id) => request.get(`/order/sell/${id}`),
  add: (data) => request.post('/order/sell', data),
  audit: (data) => request.put('/order/sell/audit', data),
  pay: (id) => request.put(`/order/sell/pay/${id}`),
  cancel: (id) => request.put(`/order/sell/cancel/${id}`),
  complete: (id) => request.put(`/order/sell/complete/${id}`),
  remove: (ids) => request.delete(`/order/sell/${ids.join(',')}`),
  exportExcel: (params) => download('/order/sell/export', params, '售房订单.xlsx')
}

export const payApi = {
  list: (params) => request.get('/order/pay/list', { params }),
  get: (id) => request.get(`/order/pay/${id}`),
  exportExcel: (params) => download('/order/pay/export', params, '支付流水.xlsx')
}

export const appointmentApi = {
  list: (params) => request.get('/order/appointment/list', { params }),
  get: (id) => request.get(`/order/appointment/${id}`),
  add: (data) => request.post('/order/appointment', data),
  process: (data) => request.put('/order/appointment/process', data),
  cancel: (id) => request.put(`/order/appointment/cancel/${id}`),
  remove: (ids) => request.delete(`/order/appointment/${ids.join(',')}`)
}

// ---------------- 统计 ----------------
export const statApi = {
  overview: () => request.get('/stat/dashboard/overview'),
  trend: (months = 6) => request.get('/stat/dashboard/trend', { params: { months } }),
  community: () => request.get('/stat/dashboard/community'),
  exportExcel: () => download('/stat/dashboard/export', {}, '小区房源统计.xlsx')
}

// ---------------- 在线聊天（实时消息走 STOMP，REST 负责会话/历史/已读） ----------------
export const chatApi = {
  startConversation: (data) => request.post('/chat/conversation', data),
  conversationList: () => request.get('/chat/conversation/list'),
  messageList: (conversationId, params = {}) =>
    request.get('/chat/message/list', { params: { conversationId, ...params } }),
  // 发送/撤回走 REST（不依赖 WebSocket 实时连接；令牌失效自然 401，服务端强制）
  send: (data) => request.post('/chat/message/send', data),
  recall: (data) => request.put('/chat/message/recall', data),
  hideConversation: (id) => request.put(`/chat/conversation/hide/${id}`),
  markRead: (conversationId) => request.put('/chat/message/read', { conversationId }),
  sellerHouses: (houseKind) => request.get('/chat/house/list', { params: { houseKind } }),
  houseStatus: (houseKind, houseId) =>
    request.get('/chat/house/status', { params: { houseKind, houseId } })
}

// ---------------- 聊天监管（管理员只读） ----------------
export const monitorApi = {
  conversations: (params) => request.get('/chat/monitor/conversations', { params }),
  messages: (conversationId, params = {}) =>
    request.get('/chat/monitor/messages', { params: { conversationId, ...params } })
}

// ---------------- 消息通知（登录态即可，离线由列表补齐） ----------------
export const noticeApi = {
  list: (params) => request.get('/notice/list', { params }),
  unreadCount: () => request.get('/notice/unreadCount'),
  read: (id) => request.put(`/notice/read/${id}`),
  readAll: () => request.put('/notice/readAll')
}