import request from './request'

export function getMyClassesApi() {
  return request.get('/classes')
}

export function getClassDetailApi(id) {
  return request.get(`/classes/${id}`)
}

export function createClassApi(data) {
  return request.post('/classes', data)
}

export function joinClassApi(data) {
  return request.post('/classes/join', data)
}

export function getClassMembersApi(id) {
  return request.get(`/classes/${id}/members`)
}

export function getClassReportApi(id, params) {
  return request.get(`/classes/${id}/report`, { params })
}

export function leaveClassApi(id) {
  return request.delete(`/classes/${id}/leave`)
}

export function deleteClassApi(id) {
  return request.delete(`/classes/${id}`)
}

export function kickClassMemberApi(classId, userId) {
  return request.delete(`/classes/${classId}/members/${userId}`)
}
