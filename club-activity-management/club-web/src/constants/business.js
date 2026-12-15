// 与后端一致的业务编码常量，展示文案由页面映射表转换，不直接拼接。
export const Role = Object.freeze({ STUDENT: 'STUDENT', LEADER: 'LEADER', ADMIN: 'ADMIN' })
export const roleNames = Object.freeze({ STUDENT: '普通学生', LEADER: '社团负责人', ADMIN: '系统管理员' })
export const Decision = Object.freeze({ APPROVE: 'APPROVE', REJECT: 'REJECT' })
export const ApplicationStatus = Object.freeze({ PENDING: 'PENDING', APPROVED: 'APPROVED', REJECTED: 'REJECTED' })
export const ActivityPhase = Object.freeze({ NOT_OPEN: 'NOT_OPEN', REGISTRATION_OPEN: 'REGISTRATION_OPEN', WAITING_START: 'WAITING_START', IN_PROGRESS: 'IN_PROGRESS', FINISHED: 'FINISHED' })
export const ActivityAuditStatus = Object.freeze({ DRAFT: 'DRAFT', PENDING: 'PENDING', APPROVED: 'APPROVED', REJECTED: 'REJECTED', CANCELLED: 'CANCELLED' })
export const RegistrationStatus = Object.freeze({ REGISTERED: 'REGISTERED', CHECKED_IN: 'CHECKED_IN', CANCELLED: 'CANCELLED' })
