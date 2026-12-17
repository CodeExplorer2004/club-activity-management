// 与后端一致的业务编码常量，展示文案由页面映射表转换，不直接拼接。
/** 用户全局角色：普通学生、社团负责人、系统管理员；roleNames 为对应展示文案。 */
export const Role = Object.freeze({ STUDENT: 'STUDENT', LEADER: 'LEADER', ADMIN: 'ADMIN' })
export const roleNames = Object.freeze({ STUDENT: '普通学生', LEADER: '社团负责人', ADMIN: '系统管理员' })
/** 审批决定：APPROVE 通过，REJECT 驳回；活动审核与入社申请审批共用。 */
export const Decision = Object.freeze({ APPROVE: 'APPROVE', REJECT: 'REJECT' })
/** 入社申请状态：PENDING 待审批，APPROVED 通过，REJECTED 驳回，WITHDRAWN 学生撤回。 */
export const ApplicationStatus = Object.freeze({ PENDING: 'PENDING', APPROVED: 'APPROVED', REJECTED: 'REJECTED', WITHDRAWN: 'WITHDRAWN' })
/** 活动实时阶段（仅已通过审核活动）：报名未开始、报名中、待开始、进行中、已结束。 */
export const ActivityPhase = Object.freeze({ NOT_OPEN: 'NOT_OPEN', REGISTRATION_OPEN: 'REGISTRATION_OPEN', WAITING_START: 'WAITING_START', IN_PROGRESS: 'IN_PROGRESS', FINISHED: 'FINISHED' })
/** 活动审核状态：DRAFT 草稿，PENDING 待审核，APPROVED 通过，REJECTED 驳回，CANCELLED 已取消。 */
export const ActivityAuditStatus = Object.freeze({ DRAFT: 'DRAFT', PENDING: 'PENDING', APPROVED: 'APPROVED', REJECTED: 'REJECTED', CANCELLED: 'CANCELLED' })
/** 活动报名状态：REGISTERED 有效报名，CHECKED_IN 已签到，CANCELLED 已取消。 */
export const RegistrationStatus = Object.freeze({ REGISTERED: 'REGISTERED', CHECKED_IN: 'CHECKED_IN', CANCELLED: 'CANCELLED' })
