import { ActivityPhase } from '../constants/business'

// 活动阶段、审核状态、报名状态的展示文案与报名按钮可用性规则。
const ACTIVITY_PHASE_LABELS = Object.freeze({
  NOT_OPEN: '报名未开始',
  REGISTRATION_OPEN: '报名中',
  WAITING_START: '待开始',
  IN_PROGRESS: '进行中',
  FINISHED: '已结束',
})

const ACTIVITY_AUDIT_STATUS_LABELS = Object.freeze({
  DRAFT: '草稿',
  PENDING: '待审核',
  REJECTED: '已驳回',
  APPROVED: '已通过',
  CANCELLED: '已取消',
})

const REGISTRATION_STATUS_LABELS = Object.freeze({
  REGISTERED: '已报名',
  CHECKED_IN: '已签到',
  CANCELLED: '已取消',
})

const REGISTRATION_ACTIONS = Object.freeze({
  NOT_OPEN: Object.freeze({ label: '报名未开始', disabled: true }),
  REGISTRATION_OPEN: Object.freeze({ label: '报名', disabled: false }),
  WAITING_START: Object.freeze({ label: '报名已截止', disabled: true }),
  IN_PROGRESS: Object.freeze({ label: '报名已截止', disabled: true }),
  FINISHED: Object.freeze({ label: '活动已结束', disabled: true }),
})

export function activityPhaseLabel(value) {
  return ACTIVITY_PHASE_LABELS[value] ?? ACTIVITY_AUDIT_STATUS_LABELS[value] ?? value
}

export function activityAuditStatusLabel(value) {
  return ACTIVITY_AUDIT_STATUS_LABELS[value] ?? value
}

export function registrationStatusLabel(value) {
  return REGISTRATION_STATUS_LABELS[value] ?? value
}

/** 阶段筛选：ALL 返回全部，ACTIVE 排除已结束和已取消，其余按阶段精确匹配。 */
export function filterActivitiesByPhase(activities, filter) {
  if (filter === 'ALL') return activities
  if (filter === 'ACTIVE') return activities.filter((activity) => activity.phase !== ActivityPhase.FINISHED && activity.phase !== 'CANCELLED')
  return activities.filter((activity) => activity.phase === filter)
}

export function registrationActionForPhase(phase) {
  return REGISTRATION_ACTIONS[phase] ?? { label: '暂不可报名', disabled: true }
}

export function firstInProgressActivityId(activities) {
  return activities.find((activity) => activity.phase === ActivityPhase.IN_PROGRESS)?.id ?? null
}
