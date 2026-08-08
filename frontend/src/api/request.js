import axios from 'axios'
import router from '../router'
import { useAuthStore } from '../store/auth'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000
})

let isRefreshing = false
let pendingQueue = []

const normalizeError = (error) => error?.response?.data || error

const redirectToLogin = async () => {
  const currentPath = router.currentRoute.value?.path
  if (currentPath !== '/login') {
    await router.replace('/login')
  }
}

const processQueue = (error, token = null) => {
  pendingQueue.forEach(({ resolve, reject }) => {
    if (error) reject(error)
    else resolve(token)
  })
  pendingQueue = []
}

request.interceptors.request.use((config) => {
  const url = config.url || ''
  const isPublicEndpoint = url.startsWith('/auth/') || url.startsWith('/install/')
  if (!isPublicEndpoint) {
    const authStore = useAuthStore()
    if (authStore.token) {
      config.headers = config.headers || {}
      config.headers.Authorization = `Bearer ${authStore.token}`
    }
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
      return Promise.reject(body)
    }
    return body
  },
  async (error) => {
    const originalRequest = error.config
    if (!originalRequest) {
      return Promise.reject(normalizeError(error))
    }

    if (error.response?.status === 401 && !originalRequest._retried) {
      const authStore = useAuthStore()
      const refreshToken = authStore.refreshToken

      if (!refreshToken) {
        authStore.clearAuth()
        await redirectToLogin()
        return Promise.reject(normalizeError(error))
      }

      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          pendingQueue.push({ resolve, reject })
        })
          .then((token) => {
            originalRequest._retried = true
            originalRequest.headers = originalRequest.headers || {}
            originalRequest.headers.Authorization = `Bearer ${token}`
            return request(originalRequest)
          })
          .catch((queueError) => Promise.reject(normalizeError(queueError)))
      }

      isRefreshing = true
      originalRequest._retried = true

      try {
        const rawAxios = axios.create({
          baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
          timeout: 30000
        })
        const res = await rawAxios.post('/auth/refresh', { refreshToken })
        const refreshBody = res.data
        if (refreshBody?.code !== 200) {
          throw new Error(refreshBody?.message || '刷新响应失败')
        }
        const newToken = refreshBody?.data?.token
        const newRefreshToken = refreshBody?.data?.refreshToken
        if (!newToken) {
          throw new Error('刷新响应缺少token')
        }
        authStore.setToken(newToken, newRefreshToken)
        processQueue(null, newToken)
        originalRequest.headers = originalRequest.headers || {}
        originalRequest.headers.Authorization = `Bearer ${newToken}`
        return request(originalRequest)
      } catch (refreshError) {
        processQueue(refreshError)
        authStore.clearAuth()
        await redirectToLogin()
        return Promise.reject(normalizeError(refreshError))
      } finally {
        isRefreshing = false
      }
    }

    return Promise.reject(normalizeError(error))
  }
)

export default request
