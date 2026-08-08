import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../store/auth'

const StudentLayout = () => import('../layouts/StudentLayout.vue')
const AdminLayout = () => import('../layouts/AdminLayout.vue')
const TeacherLayout = () => import('../layouts/TeacherLayout.vue')

const safeGet = (key) => {
  try {
    return localStorage.getItem(key)
  } catch {
    return null
  }
}

const parseStoredUser = () => {
  const raw = safeGet('user')
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

const decodeBase64Url = (value) => {
  const normalized = value.replace(/-/g, '+').replace(/_/g, '/')
  const padded = normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=')
  return atob(padded)
}

const parseTokenPayload = (token) => {
  if (!token) return null
  const parts = token.split('.')
  if (parts.length < 2) return null
  try {
    return JSON.parse(decodeBase64Url(parts[1]))
  } catch {
    return null
  }
}

const isTokenExpired = (token) => {
  const payload = parseTokenPayload(token)
  if (!payload?.exp) return false
  return payload.exp * 1000 <= Date.now()
}

const getHomePathByRole = (roleCode) => {
  if (roleCode === 'ADMIN') return '/admin/dashboard'
  if (roleCode === 'TEACHER') return '/teacher/dashboard'
  return '/student/dashboard'
}

const getDefaultHomePath = () => {
  const token = safeGet('token')
  const user = parseStoredUser()
  if (!token || !user?.roleCode || isTokenExpired(token)) {
    return '/login'
  }
  return getHomePathByRole(user.roleCode)
}

const routes = [
  { path: '/', redirect: () => getDefaultHomePath() },
  { path: '/login', component: () => import('../views/auth/Login.vue'), meta: { public: true } },
  { path: '/register', component: () => import('../views/auth/Register.vue'), meta: { public: true } },
  { path: '/forgot-password', component: () => import('../views/auth/ForgotPassword.vue'), meta: { public: true } },
  {
    path: '/student',
    component: StudentLayout,
    meta: { requiresAuth: true, roles: ['USER', 'ADMIN'] },
    children: [
      { path: 'dashboard', component: () => import('../views/student/dashboard/Index.vue') },
      { path: 'today', component: () => import('../views/student/plan/TodayPlan.vue') },
      { path: 'qa', component: () => import('../views/student/qa/QaChat.vue') },
      { path: 'exercise', component: () => import('../views/student/exercise/ExerciseCenter.vue') },
      { path: 'wrong', component: () => import('../views/student/wrong/WrongBook.vue') },
      { path: 'summary', component: () => import('../views/student/summary/SummaryCenter.vue') },
      { path: 'goal', component: () => import('../views/student/goal/GoalCenter.vue') },
      { path: 'record', component: () => import('../views/student/record/RecordList.vue') },
      { path: 'profile', component: () => import('../views/student/profile/ProfileCenter.vue') },
      { path: 'documents', component: () => import('../views/student/document/DocumentCenter.vue') },
      { path: 'review', component: () => import('../views/student/review/ReviewCenter.vue') },
      { path: 'messages', component: () => import('../views/student/message/MessageCenter.vue') },
      { path: 'points', component: () => import('../views/student/points/PointsCenter.vue') },
      { path: 'class', component: () => import('../views/student/class/ClassList.vue') },
      { path: 'class/:id', component: () => import('../views/student/class/ClassDetail.vue') },
      { path: 'class/:id/community', component: () => import('../views/student/class/ClassCommunity.vue') },
      { path: 'agent', component: () => import('../views/student/agent/AgentChat.vue') }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAuth: true, roles: ['ADMIN'] },
    children: [
      { path: 'dashboard', component: () => import('../views/admin/dashboard/Index.vue') },
      { path: 'users', component: () => import('../views/admin/user/UserList.vue') },
      { path: 'class', component: () => import('../views/admin/class/ClassList.vue') },
      { path: 'ai-config', component: () => import('../views/admin/ai/AiConfigList.vue') },
      { path: 'subjects', component: () => import('../views/admin/subject/SubjectList.vue') },
      { path: 'knowledge-points', component: () => import('../views/admin/knowledge/KnowledgePointList.vue') },
      { path: 'email-config', component: () => import('../views/admin/email/EmailConfig.vue') },
      { path: 'login-captcha-config', component: () => import('../views/admin/captcha/LoginCaptchaConfig.vue') },
      { path: 'notification', component: () => import('../views/admin/notification/NotificationSend.vue') }
    ]
  },
  {
    path: '/teacher',
    component: TeacherLayout,
    meta: { requiresAuth: true, roles: ['TEACHER'] },
    children: [
      { path: 'dashboard', component: () => import('../views/teacher/dashboard/Index.vue') },
      { path: 'class', component: () => import('../views/teacher/class/ClassManagement.vue') },
      { path: 'class/:id', component: () => import('../views/teacher/class/ClassDetail.vue') },
      { path: 'notification', component: () => import('../views/teacher/notification/TeacherNotificationSend.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()

  if (to.meta.public) {
    next()
    return
  }

  // Deny-by-default: require explicit meta.public or meta.requiresAuth
  if (!to.meta.requiresAuth && !to.meta.public) {
    authStore.clearAuth()
    next('/login')
    return
  }

  if (to.meta.requiresAuth) {
    if (!authStore.token) {
      authStore.clearAuth()
      next('/login')
      return
    }

    if (isTokenExpired(authStore.token)) {
      authStore.clearAuth()
      next('/login')
      return
    }

    if (!authStore.user?.roleCode) {
      authStore.clearAuth()
      next('/login')
      return
    }
  }

  if (to.meta.roles && !to.meta.roles.includes(authStore.user?.roleCode)) {
    ElMessage.error('无权限访问该页面')
    next(getHomePathByRole(authStore.user?.roleCode))
    return
  }

  next()
})

export default router
