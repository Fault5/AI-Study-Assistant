import request from './request'

export function sendNotificationApi(data) {
  return request.post('/notifications/send', data)
}

export function sendToStudentsApi(data) {
  return request.post('/notifications/send-to-students', data)
}

export function broadcastNotificationApi(data) {
  return request.post('/notifications/broadcast', data)
}
