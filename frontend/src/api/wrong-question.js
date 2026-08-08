import request from './request'

export const listWrongQuestionsApi = (params) => request.get('/wrong-questions', { params })
export const getWrongQuestionDetailApi = (id) => request.get(`/wrong-questions/${id}`)
export const updateWrongQuestionMasteredApi = (id, data) => request.put(`/wrong-questions/${id}/mastered`, data)
export const redoWrongQuestionsApi = (data) => request.post('/wrong-questions/redo', data)
export const getWeakAnalysisApi = () => request.get('/wrong-questions/weak-analysis')
export const getDueTodayApi = () => request.get('/wrong-questions/due-today')
export const generateFlashcardsApi = (params) => request.post('/wrong-questions/flashcards', null, { params })

export const exportWrongQuestionsApi = async (params = {}) => {
  const format = params.format || 'excel'
  const res = await request.get('/wrong-questions/export', {
    params,
    responseType: 'blob'
  })
  const url = URL.createObjectURL(res.data)
  const link = document.createElement('a')
  link.href = url
  link.download = `错题本.${format}`
  link.click()
  URL.revokeObjectURL(url)
}
