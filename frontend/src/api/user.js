import request from './request'

export const updateProfileApi = (data) => request.put('/user/profile', data)
export const changePasswordApi = (data) => request.put('/user/password', data)
export const uploadAvatarApi = (formData) => request.post('/user/avatar', formData, {
  headers: { 'Content-Type': 'multipart/form-data' }
})
