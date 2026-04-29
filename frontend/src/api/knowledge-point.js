import request from './request'

export const listKnowledgePointsApi = (subjectId) => request.get('/knowledge-points', { params: { subjectId } })

export const listAdminKnowledgePointsApi = (subjectId) => request.get('/admin/knowledge-points', { params: { subjectId } })
export const createKnowledgePointApi = (data) => request.post('/admin/knowledge-points', data)
export const updateKnowledgePointApi = (id, data) => request.put(`/admin/knowledge-points/${id}`, data)
export const deleteKnowledgePointApi = (id) => request.delete(`/admin/knowledge-points/${id}`)
