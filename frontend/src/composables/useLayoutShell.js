import { computed, ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'
import { getUnreadCountApi } from '../api/message'

export const useLayoutShell = (fallbackName = '?') => {
  const router = useRouter()
  const route = useRoute()
  const authStore = useAuthStore()
  const sidebarOpen = ref(false)
  const unreadCount = ref(0)
  let unreadTimer = null

  const avatarInitial = computed(() => {
    const name = authStore.user?.nickname || authStore.user?.username || fallbackName
    return name.charAt(0).toUpperCase()
  })

  const logout = () => {
    authStore.clearAuth()
    router.push('/login')
  }

  const toggleSidebar = () => {
    sidebarOpen.value = !sidebarOpen.value
  }

  const closeSidebar = () => {
    sidebarOpen.value = false
  }

  const refreshUnreadCount = async () => {
    try {
      const res = await getUnreadCountApi()
      unreadCount.value = Number(res?.data?.total || 0)
    } catch {
      // ignore
    }
  }

  watch(
    () => route.path,
    () => {
      sidebarOpen.value = false
      refreshUnreadCount()
    }
  )

  onMounted(() => {
    refreshUnreadCount()
    unreadTimer = setInterval(refreshUnreadCount, 30000)
  })

  onBeforeUnmount(() => {
    if (unreadTimer) {
      clearInterval(unreadTimer)
    }
  })

  return {
    authStore,
    route,
    sidebarOpen,
    avatarInitial,
    unreadCount,
    refreshUnreadCount,
    logout,
    toggleSidebar,
    closeSidebar
  }
}
