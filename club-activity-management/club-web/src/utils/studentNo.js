/**
 * 学号是固定长度的业务编号，不转换为数字，避免丢失开头的 0。
 */
export function isValidStudentNo(value) {
  return typeof value === 'string' && /^\d{10}$/.test(value)
}
