import request from './request'

export const loginApi = (data) => request.post('/auth/login', data)
export const loginByEmailOtpApi = (data) => request.post('/auth/login-by-email-otp', data)
export const registerApi = (data) => request.post('/auth/register', data)
export const sendEmailOtpApi = (data) => request.post('/auth/send-email-otp', data)
export const resetPasswordByEmailOtpApi = (data) => request.post('/auth/reset-password-by-email-otp', data)
export const currentUserApi = () => request.get('/user/me')
export const refreshTokenApi = (refreshToken) =>
  request.post('/auth/refresh', { refreshToken }, { _isRefresh: true })
