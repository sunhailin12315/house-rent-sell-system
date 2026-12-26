import request from './request'

/** C 端门户公开只读接口（匿名可访问，见 SecurityConfig /portal/** 放行） */
export const portalApi = {
  stats: () => request.get('/portal/stats'),
  houses: (params) => request.get('/portal/houses', { params }),
  house: (category, id) => request.get(`/portal/houses/${category}/${id}`),
  contact: (category, id) => request.get(`/portal/houses/${category}/${id}/contact`),
  communities: (params) => request.get('/portal/communities', { params }),
  community: (id) => request.get(`/portal/communities/${id}`)
}

/** 收藏（仅登录态） */
export const favoriteApi = {
  list: (params) => request.get('/listing/favorite/list', { params }),
  check: (houseKind, houseId) => request.get('/listing/favorite/check', { params: { houseKind, houseId } }),
  add: (houseKind, houseId) => request.post(`/listing/favorite/${houseKind}/${houseId}`),
  cancel: (houseKind, houseId) => request.delete(`/listing/favorite/${houseKind}/${houseId}`)
}