import request from './request'

export const listEnabledSubjectsApi = () => request.get('/subjects/enabled')
export const listAdminSubjectsApi = () => request.get('/admin/subjects')
export const createSubjectApi = (data) => request.post('/admin/subjects', data)
export const updateSubjectApi = (id, data) => request.put(`/admin/subjects/${id}`, data)
export const deleteSubjectApi = (id) => request.delete(`/admin/subjects/${id}`)
