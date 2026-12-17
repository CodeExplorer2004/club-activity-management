import { http } from '../utils/http'

// 管理端统计接口，仅管理员可访问。
export const dashboardApi = {
  summary: () => http.get('/admin/dashboard'),
}
