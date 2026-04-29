import request from './request'

export function getPointsInfoApi() {
  return request.get('/points/info')
}

export function getPointLogsApi(params) {
  return request.get('/points/logs', { params })
}

export function getAchievementsApi() {
  return request.get('/achievements')
}
