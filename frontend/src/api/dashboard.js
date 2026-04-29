import request from './request'

export const getStudentDashboardApi = () => request.get('/dashboard/student')
export const getAdminDashboardApi = () => request.get('/admin/dashboard')
export const getTeacherDashboardApi = () => request.get('/teacher/dashboard')
