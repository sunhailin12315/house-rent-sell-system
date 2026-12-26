import request from './request'

/** 认证与个人中心（复用后台存量接口，会员权限已覆盖） */
export const authApi = {
  login: (data) => request.post('/login', data),
  register: (data) => request.post('/register', data),
  logout: () => request.post('/logout'),
  getInfo: () => request.get('/getInfo'),
  profile: () => request.get('/system/user/profile'),
  updateProfile: (data) => request.put('/system/user/profile', data),
  updatePwd: (data) => request.put('/system/user/profile/updatePwd', data)
}