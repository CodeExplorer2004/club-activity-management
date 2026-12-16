const ISO_DATE_TIME = /^(\d{4}-\d{2}-\d{2})T(\d{2}:\d{2})(?::(\d{2}))?(?:\.\d+)?$/

/** 将后端 ISO 时间（2026-12-08T08:00:00）转为界面展示格式（2026-12-08 08:00:00）。 */
export function formatDateTime(value) {
  if (!value) return ''
  const match = ISO_DATE_TIME.exec(value)
  if (!match) return value
  return `${match[1]} ${match[2]}:${match[3] ?? '00'}`
}
