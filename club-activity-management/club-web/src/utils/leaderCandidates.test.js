import { describe, expect, it } from 'vitest'
import { eligibleLeaderCandidates } from './leaderCandidates'

describe('eligibleLeaderCandidates', () => {
  it('keeps enabled students including existing leaders and excludes other accounts', () => {
    const users = [
      { id: 1, studentNo: 'admin', realName: '管理员', enabled: true, roles: ['ADMIN'] },
      { id: 2, studentNo: '2026000001', realName: '普通学生', enabled: true, roles: ['STUDENT'] },
      { id: 3, studentNo: '2026000002', realName: '已有负责人', enabled: true, roles: ['STUDENT', 'LEADER'] },
      { id: 4, studentNo: '2026000003', realName: '停用学生', enabled: false, roles: ['STUDENT'] },
    ]

    expect(eligibleLeaderCandidates(users).map((user) => user.id)).toEqual([2, 3])
  })
})
