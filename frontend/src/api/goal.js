import request from './request'

/** 用户所有 ACTIVE 目标 */
export function listMyGoalsApi() {
  return request.get('/goals')
}

/** 兼容旧前端：第一个 ACTIVE 目标 */
export function getMyGoalApi() {
  return request.get('/goals/me')
}

/** 创建/更新分数目标 */
export function updateMyGoalApi(data) {
  return request.put('/goals/me', data)
}

/** 归档目标（ACHIEVED / ABANDONED / EXPIRED） */
export function archiveGoalApi(goalId, status) {
  return request.post(`/goals/${goalId}/archive`, null, { params: { status } })
}
