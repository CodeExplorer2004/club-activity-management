import { http } from '../utils/http'

export const userApi = {
  list: (params) => http.get('/admin/users', { params }),
  leaderCandidates: (params) => http.get('/admin/users/leader-candidates', { params }),
}
