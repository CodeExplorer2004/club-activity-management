import { describe, expect, it } from 'vitest'
import {
  activityAuditStatusLabel,
  activityPhaseLabel,
  filterActivitiesByPhase,
  firstInProgressActivityId,
  registrationActionForPhase,
  registrationStatusLabel,
} from './activityPresentation'

describe('activity presentation', () => {
  it('maps known states to Chinese and preserves unknown values', () => {
    expect(activityPhaseLabel('NOT_OPEN')).toBe('报名未开始')
    expect(activityPhaseLabel('REGISTRATION_OPEN')).toBe('报名中')
    expect(activityPhaseLabel('WAITING_START')).toBe('待开始')
    expect(activityPhaseLabel('IN_PROGRESS')).toBe('进行中')
    expect(activityPhaseLabel('FINISHED')).toBe('已结束')
    expect(activityAuditStatusLabel('DRAFT')).toBe('草稿')
    expect(activityAuditStatusLabel('PENDING')).toBe('待审核')
    expect(activityAuditStatusLabel('REJECTED')).toBe('已驳回')
    expect(activityAuditStatusLabel('APPROVED')).toBe('已通过')
    expect(registrationStatusLabel('REGISTERED')).toBe('已报名')
    expect(registrationStatusLabel('CHECKED_IN')).toBe('已签到')
    expect(registrationStatusLabel('CANCELLED')).toBe('已取消')
    expect(activityPhaseLabel('DRAFT')).toBe('草稿')
    expect(activityPhaseLabel('PENDING')).toBe('待审核')
    expect(activityPhaseLabel('REJECTED')).toBe('已驳回')
    expect(activityPhaseLabel('NEW_PHASE')).toBe('NEW_PHASE')
  })

  it('filters all, unfinished, and one exact activity phase', () => {
    const activities = [
      { id: 1, phase: 'NOT_OPEN' },
      { id: 2, phase: 'REGISTRATION_OPEN' },
      { id: 3, phase: 'WAITING_START' },
      { id: 4, phase: 'IN_PROGRESS' },
      { id: 5, phase: 'FINISHED' },
    ]

    expect(filterActivitiesByPhase(activities, 'ACTIVE').map((item) => item.id))
      .toEqual([1, 2, 3, 4])
    expect(filterActivitiesByPhase(activities, 'ALL').map((item) => item.id))
      .toEqual([1, 2, 3, 4, 5])
    expect(filterActivitiesByPhase(activities, 'FINISHED').map((item) => item.id))
      .toEqual([5])
  })

  it('allows registration only while registration is open', () => {
    expect(filterActivitiesByPhase([{ id: 6, phase: 'CANCELLED' }], 'ACTIVE')).toEqual([])
    expect(activityPhaseLabel('CANCELLED')).toBe('已取消')
    expect(registrationActionForPhase('NOT_OPEN'))
      .toEqual({ label: '报名未开始', disabled: true })
    expect(registrationActionForPhase('REGISTRATION_OPEN'))
      .toEqual({ label: '报名', disabled: false })
    expect(registrationActionForPhase('WAITING_START'))
      .toEqual({ label: '报名已截止', disabled: true })
    expect(registrationActionForPhase('IN_PROGRESS'))
      .toEqual({ label: '报名已截止', disabled: true })
    expect(registrationActionForPhase('FINISHED'))
      .toEqual({ label: '活动已结束', disabled: true })
  })

  it('chooses only the first in-progress activity for attendance', () => {
    expect(firstInProgressActivityId([
      { id: 1, phase: 'WAITING_START' },
      { id: 2, phase: 'IN_PROGRESS' },
      { id: 3, phase: 'IN_PROGRESS' },
    ])).toBe(2)
    expect(firstInProgressActivityId([{ id: 1, phase: 'FINISHED' }])).toBeNull()
  })
})
