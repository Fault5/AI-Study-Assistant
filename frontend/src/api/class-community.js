import request from './request'

export const listClassPostsApi = (classId) => request.get(`/classes/${classId}/posts`)
export const createClassPostApi = (classId, data) => request.post(`/classes/${classId}/posts`, data)

export const listClassChallengesApi = (classId) => request.get(`/classes/${classId}/challenges`)
export const createClassChallengeApi = (classId, data) => request.post(`/classes/${classId}/challenges`, data)
export const submitClassChallengeApi = (classId, challengeId, data) => request.post(`/classes/${classId}/challenges/${challengeId}/submit`, data)
export const listClassChallengeRankingsApi = (classId, challengeId) =>
  request.get(`/classes/${classId}/challenges/rankings`, { params: { challengeId } })
