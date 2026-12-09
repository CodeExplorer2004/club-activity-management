import { Role } from '../constants/business'
/**
 * 前端只展示可选账号以减少误操作；后端仍会再次验证，不能把这里当作权限边界。
 * 已经具有 LEADER 角色的学生继续保留，以支持一人负责多个社团。
 */
export function eligibleLeaderCandidates(users) {
  return users.filter((user) => user.enabled && user.roles?.includes(Role.STUDENT))
}
