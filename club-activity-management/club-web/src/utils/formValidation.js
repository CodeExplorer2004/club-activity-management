import { isValidStudentNo } from './studentNo'

/** 表单前置校验：必填项、长度上限、学号与密码格式以及活动时间顺序，与后端校验规则保持一致。 */
export function validateForm(type, form) {
  const required = {
    login: [['studentNo', '账号'], ['password', '密码']],
    register: [['realName', '姓名']],
    profile: [['realName', '姓名']],
    password: [['oldPassword', '原密码']],
    club: [['name', '社团名称'], ['description', '社团简介']],
    activity: [['title', '活动名称'], ['description', '活动详情'], ['location', '活动地点']],
    application: [['reason', '申请理由']],
  }
  for (const [field, label] of required[type] || []) {
    if (!form[field]?.trim()) return `请填写${label}`
  }
  const limits = { profile: { realName: 64 }, register: { realName: 64 }, club: { name: 100, description: 1000 }, activity: { title: 120, description: 2000, location: 200 }, application: { reason: 500 }, review: { content: 1000 } }
  for (const [field, max] of Object.entries(limits[type] || {})) {
    if (form[field]?.length > max) return `内容不能超过${max}个字符`
  }
  if (type === 'register') {
    if (!isValidStudentNo(form.studentNo)) return '请输入10位数字学号'
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,32}$/.test(form.password || '')) return '密码必须为8到32位，并同时包含字母和数字'
  }
  if (type === 'password') {
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,32}$/.test(form.newPassword || '')) return '新密码必须为8到32位，并同时包含字母和数字'
    if (new TextEncoder().encode(form.newPassword).length > 72) return '密码的 UTF-8 编码不能超过72字节'
    if (form.newPassword === form.oldPassword) return '新密码不能与原密码相同'
    if (form.confirmation !== form.newPassword) return '两次输入的新密码不一致'
  }
  if (type === 'club' && !form.leaderUserId) return '请选择社团负责人'
  if (type === 'activity') {
    if (!form.clubId) return '请选择所属社团'
    if (!Number.isInteger(form.capacity) || form.capacity < 1) return '人数上限至少为1'
    const times = [form.signupStartAt, form.signupEndAt, form.startAt, form.endAt].map((time) => time ? new Date(time).getTime() : NaN)
    if (times.some((time) => !Number.isFinite(time))) return '请完整填写活动和报名时间'
    // 按 报名开始 < 报名截止 < 活动开始 < 活动结束 严格递增，前端只比较时间戳，时区换算交给后端。
    if (!(times[0] < times[1] && times[1] < times[2] && times[2] < times[3])) return '时间顺序应为报名开始 < 报名截止 < 活动开始 < 活动结束'
  }
  if (type === 'review' && (!Number.isInteger(form.score) || form.score < 1 || form.score > 5)) return '评分必须在1到5之间'
  return ''
}
