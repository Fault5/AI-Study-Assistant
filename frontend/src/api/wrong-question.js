import request from './request'

export const listWrongQuestionsApi = (params) => request.get('/wrong-questions', { params })
export const getWrongQuestionDetailApi = (id) => request.get(`/wrong-questions/${id}`)
export const updateWrongQuestionMasteredApi = (id, data) => request.put(`/wrong-questions/${id}/mastered`, data)
export const redoWrongQuestionsApi = (data) => request.post('/wrong-questions/redo', data)
export const getWeakAnalysisApi = () => request.get('/wrong-questions/weak-analysis')
export const getDueTodayApi = () => request.get('/wrong-questions/due-today')

export const exportWrongQuestionsApi = (params = {}) => {
  const query = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== null && value !== undefined && value !== '') {
      query.append(key, String(value))
    }
  })
  const suffix = query.toString() ? `?${query.toString()}` : ''
  window.open(`/api/wrong-questions/export${suffix}`)
}
