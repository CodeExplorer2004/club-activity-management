import { http } from '../utils/http'

export const dashboardApi = {
  summary: () => http.get('/admin/dashboard'),
}
