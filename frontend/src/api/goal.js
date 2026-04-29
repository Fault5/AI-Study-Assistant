import request from './request'

export function getMyGoalApi() {
  return request.get('/goals/me')
}

export function updateMyGoalApi(data) {
  return request.put('/goals/me', data)
}
