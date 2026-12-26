import request from './request'

/** 系统通知（house-chat 模块存量接口，仅登录态） */
export const noticeApi = {
  list: (params) => request.get('/notice/list', { params }),
  unreadCount: () => request.get('/notice/unreadCount'),
  read: (id) => request.put(`/notice/read/${id}`),
  readAll: () => request.put('/notice/readAll')
}