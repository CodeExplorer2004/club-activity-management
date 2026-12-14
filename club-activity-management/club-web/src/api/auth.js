import { http } from '../utils/http'

export const authApi = {
  updateProfile: (payload) => http.put('/me/profile', payload),
  changePassword: (payload) => http.put('/me/password', payload),
  login: (payload) => http.post('/auth/login', payload),
  register: (payload) => http.post('/auth/register', payload),
  me: () => http.get('/auth/me'),
  logout: () => http.post('/auth/logout'),
}
