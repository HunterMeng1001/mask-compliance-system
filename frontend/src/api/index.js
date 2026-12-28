import request from '@/utils/request'

// ===================== 抓拍记录 =====================
export function getCaptures (params) {
  return request({ url: '/captures', method: 'get', params })
}
export function getCaptureDetail (id) {
  return request({ url: '/captures/' + id, method: 'get' })
}

// ===================== 统计 =====================
export function getSummary (date) {
  return request({ url: '/stats/summary', method: 'get', params: { date } })
}
export function getDaily (params) {
  return request({ url: '/stats/daily', method: 'get', params })
}
export function getTrend (days) {
  return request({ url: '/stats/trend', method: 'get', params: { days } })
}
export function getHourly (date) {
  return request({ url: '/stats/hourly', method: 'get', params: { date } })
}
export function getProfile (date) {
  return request({ url: '/stats/profile', method: 'get', params: { date } })
}
export function getCapDistribution () {
  return request({ url: '/stats/cap-distribution', method: 'get' })
}

// ===================== 口罩告警 =====================
export function getMaskAlerts (params) {
  return request({ url: '/alerts', method: 'get', params })
}
export function getMaskAlertSummary () {
  return request({ url: '/alerts/summary', method: 'get' })
}
export function handleMaskAlert (id, note) {
  return request({ url: '/alerts/' + id + '/handle', method: 'post', params: { note } })
}

// ===================== 人像识别 / 告警 =====================
export function getPersonSummary (date) {
  return request({ url: '/persons/summary', method: 'get', params: { date } })
}
export function getPersonAlerts (params) {
  return request({ url: '/persons/alerts', method: 'get', params })
}
export function getPersonAlertSummary () {
  return request({ url: '/persons/alerts/summary', method: 'get' })
}
export function handlePersonAlert (id, note) {
  return request({ url: '/persons/alerts/' + id + '/handle', method: 'post', params: { note } })
}

// ===================== 穿搭建议 =====================
export function getOutfitList (params) {
  return request({ url: '/outfit/list', method: 'get', params })
}
export function generateOutfit () {
  return request({ url: '/outfit/generate', method: 'post' })
}

// ===================== 盒子同步 =====================
export function syncBox () {
  return request({ url: '/sync', method: 'post' })
}