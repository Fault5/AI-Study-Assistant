import request from './request'

export const listAiConfigsApi = () => request.get('/admin/ai-config')
export const saveAiConfigApi = (data) => request.post('/admin/ai-config', data)
export const enableAiConfigApi = (id) => request.post(`/admin/ai-config/${id}/enable`)
export const testAiConfigApi = (id) => request.get(`/admin/ai-config/${id}/test`)
export const testAiConfigPayloadApi = (data) => request.post('/admin/ai-config/test', data)

export const listUsersApi = (params) => request.get('/admin/users', { params })
export const createUserApi = (data) => request.post('/admin/users', data)
export const updateUserStatusApi = (id, status) => request.put(`/admin/users/${id}/status`, null, { params: { status } })
export const updateUserRoleApi = (id, roleCode) => request.put(`/admin/users/${id}/role`, null, { params: { roleCode } })
export const resetUserPasswordApi = (id, newPassword) => request.put(`/admin/users/${id}/reset-password`, null, { params: { newPassword } })

export const listAllClassesApi = () => request.get('/admin/classes')
export const adminDeleteClassApi = (id) => request.delete(`/admin/classes/${id}`)

export const getLoginCaptchaConfigApi = () => request.get('/admin/login-captcha-config')
export const saveLoginCaptchaConfigApi = (data) => request.put('/admin/login-captcha-config', data)
export const testLoginCaptchaConfigApi = (data) => request.post('/admin/login-captcha-config/test', data)
