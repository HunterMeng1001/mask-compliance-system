// 枚举值 → 中文 及 标签颜色（与后端字段保持一致）

export function maskLevelText (v) {
  if (v === 0) return '规范佩戴'
  if (v === 1) return '露鼻'
  if (v === 2) return '未佩戴'
  return '未知'
}

export function maskLevelTag (v) {
  if (v === 0) return 'success'
  if (v === 1) return 'warning'
  if (v === 2) return 'danger'
  return 'info'
}

export function identityText (v) {
  if (v === 0) return '陌生人'
  if (v === 1) return '白名单命中'
  if (v === 2) return '黑名单告警'
  return '-'
}

export function identityTag (v) {
  if (v === 0) return 'info'
  if (v === 1) return 'success'
  if (v === 2) return 'danger'
  return 'info'
}

export function aliveText (v) {
  if (v === 1) return '非活体'
  if (v === 2) return '活体'
  return '-'
}

export function aliveTag (v) {
  if (v === 1) return 'danger'
  if (v === 2) return 'success'
  return 'info'
}

export function alarmText (v) {
  if (v === 0) return '无告警'
  if (v === 1) return '黑白名单告警'
  if (v === 2) return '陌生人库告警'
  if (v === 3) return '比中陌生人库告警'
  return '-'
}

export function capStyleText (v) {
  if (!v) return '-'
  if (v === 'hat_style_type_none') return '未戴帽'
  if (v === 'cap') return '棒球帽'
  if (v === 'bonnet') return '礼帽'
  if (v === 'bucket_hat') return '渔夫帽'
  if (v === 'st_hard_hat') return '安全帽'
  if (v === 'cap_style_agnostic') return '无法识别'
  return v
}

export function genderText (v) {
  if (v === 'male' || v === '1' || v === 1) return '男'
  if (v === 'female' || v === '0' || v === 0) return '女'
  return '-'
}

export function ageText (v) {
  if (v === 'st_child') return '儿童'
  if (v === 'st_adult') return '成年'
  if (v === 'st_old') return '老年'
  if (v === 'unknown') return '未知'
  return v || '-'
}

export function exprText (v) {
  if (v === 'st_calm') return '平静'
  if (v === 'st_happy') return '开心'
  if (v === 'st_surprise') return '惊讶'
  if (v === 'st_sad') return '悲伤'
  if (v === 'st_angry') return '生气'
  if (v === 'unknown') return '未知'
  return v || '-'
}

export function sourceText (v) {
  if (v === 'PUSH') return '盒子推送'
  if (v === 'PULL') return '定时拉取'
  return v || '-'
}

export function personAlertTypeText (v) {
  if (v === 1) return '黑名单告警'
  if (v === 2) return '陌生人库告警'
  if (v === 3) return '非活体告警'
  return '-'
}

export function personAlertTypeTag (v) {
  if (v === 1) return 'danger'
  if (v === 2) return 'warning'
  if (v === 3) return 'warning'
  return 'info'
}

export function todayStr () {
  const d = new Date()
  const p = n => (n < 10 ? '0' + n : '' + n)
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate())
}