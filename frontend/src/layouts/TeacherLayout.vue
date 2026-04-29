<template>
  <div class="layout" :class="{ 'sidebar-open': sidebarOpen }">
    <div class="sidebar-mask" @click="closeSidebar" />
    <!-- 侧边栏 -->
    <aside class="sidebar">
      <div class="sidebar-logo">
        <span class="logo-icon">✦</span>
        <span class="logo-text">AI 教学助手</span>
      </div>

      <nav class="sidebar-nav">
        <router-link
          v-for="item in menuItems"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: $route.path === item.path }"
          @click="closeSidebar"
        >
          <span class="nav-icon">{{ item.icon }}</span>
          <span class="nav-label">{{ item.label }}</span>
          <span class="nav-indicator" />
        </router-link>
      </nav>

      <div class="sidebar-footer">
        <div class="sidebar-version">v1.0 - 老师端</div>
      </div>
    </aside>

    <!-- 主内容区 -->
    <main class="main">
      <!-- 顶部 Header -->
      <header class="header">
        <div class="header-title">
          <button class="mobile-menu-btn" @click="toggleSidebar" aria-label="打开菜单">
            <span class="menu-bar" />
            <span class="menu-bar" />
            <span class="menu-bar" />
          </button>
          <span class="page-title">{{ currentPageTitle }}</span>
        </div>

        <div class="header-right">
          <!-- 头像 + 下拉菜单 -->
          <el-popover
            placement="bottom-end"
            :width="180"
            trigger="hover"
            popper-class="user-popover"
            :show-arrow="false"
          >
            <template #reference>
              <div class="avatar-trigger">
                <div class="avatar-circle">
                  <img v-if="authStore.user?.avatarUrl" :src="authStore.user.avatarUrl" class="avatar-img" alt="头像" />
                  <span v-else class="avatar-initial">{{ avatarInitial }}</span>
                </div>
                <span class="header-username">{{ authStore.user?.nickname || '老师' }}</span>
                <span class="avatar-caret">▾</span>
              </div>
            </template>

            <div class="user-menu">
              <div class="user-menu-item" @click="logout">
                <span class="user-menu-icon">🚪</span>
                <span>退出登录</span>
              </div>
            </div>
          </el-popover>
        </div>
      </header>

      <!-- 页面内容 -->
      <section class="content">
        <router-view />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useLayoutShell } from '../composables/useLayoutShell'

const {
  authStore,
  route,
  sidebarOpen,
  avatarInitial,
  logout,
  toggleSidebar,
  closeSidebar
} = useLayoutShell('?')

const menuItems = [
  { path: '/teacher/dashboard', icon: '🏠', label: '首页' },
  { path: '/teacher/class', icon: '👥', label: '班级管理' },
  { path: '/teacher/notification', icon: '📢', label: '发送通知' },
]

const pageTitleMap = {
  '/teacher/dashboard': '首页',
  '/teacher/class': '班级管理',
  '/teacher/notification': '发送通知',
}

const currentPageTitle = computed(() => pageTitleMap[route.path] || '')

</script>

<style scoped>
/* ===== 布局骨架 ===== */
.layout {
  display: flex;
  min-height: 100vh;
  background: #f0f2f8;
}

.sidebar-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.45);
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.2s ease;
  z-index: 90;
}

/* ===== 侧边栏 ===== */
.sidebar {
  width: 230px;
  flex-shrink: 0;
  background: linear-gradient(160deg, #1e3a5f 0%, #1e4b6e 40%, #2563eb 100%);
  display: flex;
  flex-direction: column;
  padding: 0 14px 20px;
  position: fixed;
  top: 0;
  left: 0;
  height: 100vh;
  z-index: 100;
  box-shadow: 4px 0 24px rgba(37, 99, 235, 0.18);
}

.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 26px 8px 28px;
  color: #fff;
}

.logo-icon {
  font-size: 22px;
  animation: spin-slow 8s linear infinite;
  display: inline-block;
}

@keyframes spin-slow {
  from { transform: rotate(0deg); }
  to   { transform: rotate(360deg); }
}

.logo-text {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.5px;
  background: linear-gradient(90deg, #93c5fd, #e0e7ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

/* 导航 */
.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 14px;
  border-radius: 12px;
  color: rgba(255, 255, 255, 0.65);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  position: relative;
  overflow: hidden;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.nav-item::before {
  content: '';
  position: absolute;
  inset: 0;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  opacity: 0;
  transition: opacity 0.2s;
}

.nav-item:hover {
  color: #fff;
}

.nav-item:hover::before {
  opacity: 1;
}

.nav-item.active {
  color: #fff;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(8px);
}

.nav-indicator {
  position: absolute;
  right: 10px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #60a5fa;
  opacity: 0;
  transform: scale(0);
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.nav-item.active .nav-indicator {
  opacity: 1;
  transform: scale(1);
}

.nav-icon {
  font-size: 18px;
  width: 22px;
  text-align: center;
  flex-shrink: 0;
}

.nav-label {
  flex: 1;
}

/* 侧边栏底部 */
.sidebar-footer {
  padding: 12px 8px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  text-align: center;
}

.sidebar-version {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.3);
}

/* ===== 主内容区 ===== */
.main {
  flex: 1;
  margin-left: 230px;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

/* ===== Header ===== */
.header {
  height: 64px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(37, 99, 235, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  position: sticky;
  top: 0;
  z-index: 99;
  box-shadow: 0 1px 20px rgba(37, 99, 235, 0.07);
}

.header-title {
  display: flex;
  align-items: center;
}

.page-title {
  font-size: 18px;
  font-weight: 700;
  color: #1e3a5f;
  letter-spacing: 0.3px;
}

.mobile-menu-btn {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid rgba(37, 99, 235, 0.15);
  background: rgba(37, 99, 235, 0.08);
  display: none;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 4px;
  margin-right: 12px;
  cursor: pointer;
  transition: background 0.2s, transform 0.2s;
}

.mobile-menu-btn:hover {
  background: rgba(37, 99, 235, 0.16);
  transform: translateY(-1px);
}

.menu-bar {
  width: 16px;
  height: 2px;
  background: #2563eb;
  border-radius: 999px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

/* 头像触发区 */
.avatar-trigger {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 6px 12px 6px 6px;
  border-radius: 40px;
  transition: background 0.2s;
  user-select: none;
}

.avatar-trigger:hover {
  background: rgba(37, 99, 235, 0.08);
}

.avatar-circle {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 10px rgba(37, 99, 235, 0.4);
  transition: transform 0.2s, box-shadow 0.2s;
}

.avatar-trigger:hover .avatar-circle {
  transform: scale(1.05);
  box-shadow: 0 4px 16px rgba(37, 99, 235, 0.5);
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
  display: block;
}

.avatar-initial {
  color: #fff;
  font-size: 16px;
  font-weight: 700;
}

.header-username {
  font-size: 14px;
  font-weight: 600;
  color: #374151;
}

.avatar-caret {
  font-size: 11px;
  color: #9ca3af;
  transition: transform 0.2s;
}

.avatar-trigger:hover .avatar-caret {
  transform: rotate(180deg);
}

/* ===== 页面内容 ===== */
.content {
  flex: 1;
  padding: 24px 28px;
}

@media (max-width: 1024px) {
  .sidebar {
    transform: translateX(-100%);
    transition: transform 0.25s ease;
  }

  .layout.sidebar-open .sidebar {
    transform: translateX(0);
  }

  .layout.sidebar-open .sidebar-mask {
    opacity: 1;
    pointer-events: auto;
  }

  .main {
    margin-left: 0;
  }

  .header {
    padding: 0 16px;
  }

  .mobile-menu-btn {
    display: inline-flex;
  }

  .content {
    padding: 18px 16px 72px;
  }
}

@media (max-width: 640px) {
  .page-title {
    font-size: 16px;
  }

  .header-username {
    display: none;
  }

  .header {
    height: 56px;
  }
}
</style>

<!-- 全局弹出菜单样式（无 scoped） -->
<style>
.user-popover.el-popover {
  padding: 8px !important;
  border-radius: 14px !important;
  border: 1px solid rgba(37, 99, 235, 0.12) !important;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12) !important;
  backdrop-filter: blur(12px);
  background: rgba(255, 255, 255, 0.95) !important;
}

.user-menu {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.user-menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 9px;
  font-size: 14px;
  color: #374151;
  cursor: pointer;
  text-decoration: none;
  transition: background 0.15s;
  font-weight: 500;
}

.user-menu-item:hover {
  background: rgba(37, 99, 235, 0.08);
  color: #2563eb;
}

.user-menu-icon {
  font-size: 16px;
  width: 20px;
  text-align: center;
}
</style>
