import { defineStore } from 'pinia'

const safeGet = (key) => {
  try {
    return localStorage.getItem(key)
  } catch {
    return null
  }
}

const safeSet = (key, value) => {
  try {
    localStorage.setItem(key, value)
  } catch {
    // ignore storage write failures
  }
}

const safeRemove = (key) => {
  try {
    localStorage.removeItem(key)
  } catch {
    // ignore storage remove failures
  }
}

const getStoredUser = () => {
  const raw = safeGet('user')
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    safeRemove('user')
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: safeGet('token') || '',
    refreshToken: safeGet('refreshToken') || '',
    user: getStoredUser()
  }),
  getters: {
    isAdmin: (state) => state.user?.roleCode === 'ADMIN',
    isTeacher: (state) => state.user?.roleCode === 'TEACHER'
  },
  actions: {
    persistAuth() {
      if (this.token) safeSet('token', this.token)
      else safeRemove('token')

      if (this.refreshToken) safeSet('refreshToken', this.refreshToken)
      else safeRemove('refreshToken')

      if (this.user) safeSet('user', JSON.stringify(this.user))
      else safeRemove('user')
    },
    setAuth(payload) {
      const authData = payload?.token ? payload : payload?.data
      if (!authData?.token) {
        throw new Error('登录响应缺少token')
      }
      this.token = authData.token
      this.refreshToken = authData.refreshToken || ''
      this.user = {
        username: authData.username,
        nickname: authData.nickname,
        avatarUrl: authData.avatarUrl || null,
        roleCode: authData.roleCode
      }
      this.persistAuth()
    },
    setToken(token, refreshToken) {
      this.token = token || ''
      if (typeof refreshToken === 'string') {
        this.refreshToken = refreshToken
      }
      this.persistAuth()
    },
    updateAvatar(avatarUrl) {
      if (this.user) {
        this.user = { ...this.user, avatarUrl }
        this.persistAuth()
      }
    },
    updateNickname(nickname) {
      if (this.user) {
        this.user = { ...this.user, nickname }
        this.persistAuth()
      }
    },
    clearAuth() {
      this.token = ''
      this.refreshToken = ''
      this.user = null
      this.persistAuth()
    }
  }
})
