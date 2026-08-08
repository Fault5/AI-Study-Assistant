import request from './request'

export function getDueReviewTasksApi() {
  return request.get('/review-tasks/due')
}
