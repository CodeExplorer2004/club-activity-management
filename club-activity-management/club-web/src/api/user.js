import { http } from '../utils/http'

// 管理端用户查询与负责人候选人接口。
export const userApi = {
  setEnabled: (id, enabled) => http.patch(`/admin/users/${id}/enabled`, { enabled }),
  list: (params) => http.get('/admin/users', { params }),
  leaderCandidates: (params) => http.get('/admin/users/leader-candidates', { params }),
}
