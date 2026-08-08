import request from './request'

export function checkInApi() {
  return request.post('/studyrecord/check-in')
}

export function startStudySessionApi(data) {
  return request.post('/studyrecord/session/start', data)
}

export function endStudySessionApi(data) {
  return request.post('/studyrecord/session/end', data)
}
