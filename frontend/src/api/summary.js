import request from './request'

export const generateSummaryApi = (data) => request.post('/summary/generate', data)
export const listSummariesApi = (periodType) =>
  request.get('/summary/list', { params: periodType && periodType !== 'ALL' ? { periodType } : {} })
export const deleteSummaryApi = (id) => request.delete(`/summary/${id}`)
