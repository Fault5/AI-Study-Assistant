import request from './request'

export function getMessagesApi(params) {
  return request.get('/messages', { params })
}

export function getUnreadCountApi() {
  return request.get('/messages/unread-count')
}

export function markReadApi(id) {
  return request.put(`/messages/${id}/read`)
}

export function markAllReadApi() {
  return request.put('/messages/read-all')
}

export function deleteMessageApi(id) {
  return request.delete(`/messages/${id}`)
}
