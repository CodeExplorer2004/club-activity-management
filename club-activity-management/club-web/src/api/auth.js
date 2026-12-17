import { http } from '../utils/http'

// 认证与本人账号接口，个人资料修改与密码修改都作用于当前登录用户。
export const authApi = {
  uploadAvatar: (file) => { const form = new FormData(); form.append('file', file); return http.post('/me/avatar', form) },
  removeAvatar: () => http.delete('/me/avatar'),
  updateProfile: (payload) => http.put('/me/profile', payload),
  changePassword: (payload) => http.put('/me/password', payload),
  login: (payload) => http.post('/auth/login', payload),
  register: (payload) => http.post('/auth/register', payload),
  me: () => http.get('/auth/me'),
  logout: () => http.post('/auth/logout'),
}
