import request from './request'

export const generateExerciseApi = (data) => request.post('/exercises/generate', data)
export const recommendExerciseApi = (subjectId) => request.get('/exercises/recommend', { params: { subjectId } })
export const submitExerciseApi = (data) => request.post('/exercises/submit', data)
export const listExerciseRecordsApi = () => request.get('/exercises')
export const listExercisePapersApi = (params) => request.get('/exercises/papers', { params })
export const exportExerciseRecordsApi = async () => {
  const res = await request.get('/exercises/export', { responseType: 'blob' })
  const url = URL.createObjectURL(res.data)
  const link = document.createElement('a')
  link.href = url
  link.download = '练习记录.xlsx'
  link.click()
  URL.revokeObjectURL(url)
}
