import request from './request'

/** 订单/支付/预约（复用后台存量接口；取消类接口仅登录+归属校验） */
export const orderApi = {
  leaseList: (params) => request.get('/order/lease/list', { params }),
  leaseGet: (id) => request.get(`/order/lease/${id}`),
  leaseCreate: (data) => request.post('/order/lease', data),
  leasePay: (id) => request.put(`/order/lease/pay/${id}`),
  leaseCancel: (id) => request.put(`/order/lease/cancel/${id}`),
  sellList: (params) => request.get('/order/sell/list', { params }),
  sellGet: (id) => request.get(`/order/sell/${id}`),
  sellCreate: (data) => request.post('/order/sell', data),
  sellPay: (id) => request.put(`/order/sell/pay/${id}`),
  sellCancel: (id) => request.put(`/order/sell/cancel/${id}`),
  appointmentList: (params) => request.get('/order/appointment/list', { params }),
  appointmentCreate: (data) => request.post('/order/appointment', data),
  appointmentCancel: (id) => request.put(`/order/appointment/cancel/${id}`)
}