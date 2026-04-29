<template>
  <div class="admin-layout" :class="{ 'sidebar-open': sidebarOpen }">
    <div class="sidebar-mask" @click="closeSidebar" />
    <!-- 侧边栏 -->
    <aside class="sidebar">
      <div class="sidebar-logo">
        <span class="logo-icon">⚡</span>
        <div class="logo-text-block">
          <span class="logo-title">管理后台</span>
          <span class="logo-sub">AI Study Assistant</span>
        </div>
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
        <div class="sidebar-badge">
          <span class="badge-dot" />
          系统运行正常
        </div>
      </div>
    </aside>

    <!-- 主区域 -->
    <main class="main">
      <header class="header">
        <div class="header-left">
          <button class="mobile-menu-btn" @click="toggleSidebar" aria-label="打开菜单">
            <span class="menu-bar" />
            <span class="menu-bar" />
            <span class="menu-bar" />
          </button>
          <span class="page-title">{{ currentPageTitle }}</span>
        </div>

        <div class="header-right">
          <el-popover
            placement="bottom-end"
            :width="180"
            trigger="hover"
            popper-class="user-popover"
            :show-arrow="false"
          >
            <template #reference>
              <div class="avatar-trigger">
                <div class="avatar-circle admin-avatar">
                  <img v-if="authStore.user?.avatarUrl" :src="authStore.user.avatarUrl" class="avatar-img" alt="头像" />
                  <span v-else class="avatar-initial">{{ avatarInitial }}</span>
                </div>
                <span class="header-username">{{ authStore.user?.nickname || '管理员' }}</span>
                <span class="avatar-caret">▾</span>
              </div>
            </template>
            <div class="user-menu">
              <div class="user-menu-item danger" @click="logout">
                <span class="user-menu-icon">🚪</span>
                <span>退出登录</span>
              </div>
            </div>
          </el-popover>
        </div>
      </header>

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
} = useLayoutShell('A')

const menuItems = [
  { path: '/admin/dashboard',    icon: '📊', label: '控制台' },
  { path: '/admin/users',        icon: '👥', label: '用户管理' },
  { path: '/admin/class',        icon: '🏫', label: '班级管理' },
  { path: '/admin/ai-config',    icon: '🤖', label: 'AI 配置' },
  { path: '/admin/subjects',     icon: '📚', label: '学科管理' },
  { path: '/admin/knowledge-points', icon: '🧠', label: '知识点管理' },
  { path: '/admin/email-config', icon: '📧', label: '邮件配置' },
  { path: '/admin/login-captcha-config', icon: '🔐', label: '登录风控' },
  { path: '/admin/notification', icon: '📢', label: '发送通知' },
]

const pageTitleMap = {
  '/admin/dashboard':    '控制台',
  '/admin/users':        '用户管理',
  '/admin/class':        '班级管理',
  '/admin/ai-config':    'AI 配置管理',
  '/admin/subjects':     '学科管理',
  '/admin/knowledge-points': '知识点管理',
  '/admin/email-config': '邮件服务配置',
  '/admin/login-captcha-config': '登录风控配置',
  '/admin/notification': '发送通知',
}

const currentPageTitle = computed(() => pageTitleMap[route.path] || '')
</script>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
  background: #f1f5f9;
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
  background: linear-gradient(170deg, #0f172a 0%, #1e293b 60%, #1e3a5f 100%);
  display: flex;
  flex-direction: column;
  padding: 0 14px 20px;
  position: fixed;
  top: 0;
  left: 0;
  height: 100vh;
  z-index: 100;
  box-shadow: 4px 0 24px rgba(0, 0, 0, 0.25);
}

.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 24px 8px 28px;
}

.logo-icon {
  font-size: 24px;
  animation: pulse-glow 2.5s ease-in-out infinite;
  display: inline-block;
}

@keyframes pulse-glow {
  0%, 100% { filter: drop-shadow(0 0 4px rgba(251, 191, 36, 0.6)); }
  50%       { filter: drop-shadow(0 0 12px rgba(251, 191, 36, 0.9)); }
}

.logo-text-block {
  display: flex;
  flex-direction: column;
}

.logo-title {
  font-size: 15px;
  font-weight: 700;
  color: #f1f5f9;
  letter-spacing: 0.5px;
}

.logo-sub {
  font-size: 10px;
  color: rgba(148, 163, 184, 0.7);
  margin-top: 1px;
}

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
  color: rgba(148, 163, 184, 0.85);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  position: relative;
  transition: all 0.22s cubic-bezier(0.4, 0, 0.2, 1);
}

.nav-item::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.06);
  opacity: 0;
  transition: opacity 0.2s;
}

.nav-item:hover { color: #f1f5f9; }
.nav-item:hover::before { opacity: 1; }

.nav-item.active {
  color: #fff;
  background: linear-gradient(135deg, rgba(59,130,246,0.35), rgba(37,99,235,0.2));
  border: 1px solid rgba(59, 130, 246, 0.25);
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

.nav-item.active .nav-indicator { opacity: 1; transform: scale(1); }
.nav-icon { font-size: 18px; width: 22px; text-align: center; flex-shrink: 0; }
.nav-label { flex: 1; }

.sidebar-footer {
  padding: 14px 8px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}

.sidebar-badge {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: rgba(148, 163, 184, 0.7);
}

.badge-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #4ade80;
  box-shadow: 0 0 6px rgba(74, 222, 128, 0.7);
  animation: blink 2s ease-in-out infinite;
  flex-shrink: 0;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50%       { opacity: 0.4; }
}

/* ===== 主区域 ===== */
.main { flex: 1; margin-left: 230px; display: flex; flex-direction: column; min-height: 100vh; }

.header {
  height: 64px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(59, 130, 246, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  position: sticky;
  top: 0;
  z-index: 99;
  box-shadow: 0 1px 16px rgba(0, 0, 0, 0.06);
}

.header-left { display: flex; align-items: center; }
.page-title { font-size: 18px; font-weight: 700; color: #0f172a; }

.mobile-menu-btn {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid rgba(59, 130, 246, 0.18);
  background: rgba(59, 130, 246, 0.1);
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
  background: rgba(59, 130, 246, 0.18);
  transform: translateY(-1px);
}

.menu-bar {
  width: 16px;
  height: 2px;
  background: #1d4ed8;
  border-radius: 999px;
}

.header-right { display: flex; align-items: center; }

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

.avatar-trigger:hover { background: rgba(59, 130, 246, 0.08); }

.avatar-circle {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  transition: transform 0.2s, box-shadow 0.2s;
}

.admin-avatar {
  background: linear-gradient(135deg, #1d4ed8, #3b82f6);
  box-shadow: 0 2px 10px rgba(59, 130, 246, 0.4);
}

.avatar-trigger:hover .avatar-circle {
  transform: scale(1.05);
  box-shadow: 0 4px 16px rgba(59, 130, 246, 0.5);
}

.avatar-img { width: 100%; height: 100%; object-fit: cover; border-radius: 50%; }
.avatar-initial { color: #fff; font-size: 16px; font-weight: 700; }
.header-username { font-size: 14px; font-weight: 600; color: #374151; }
.avatar-caret { font-size: 11px; color: #9ca3af; transition: transform 0.2s; }
.avatar-trigger:hover .avatar-caret { transform: rotate(180deg); }

.content { flex: 1; padding: 24px 28px; }

@media (max-width: 1024px) {
  .sidebar {
    transform: translateX(-100%);
    transition: transform 0.25s ease;
  }

  .admin-layout.sidebar-open .sidebar {
    transform: translateX(0);
  }

  .admin-layout.sidebar-open .sidebar-mask {
    opacity: 1;
    pointer-events: auto;
  }

  .main { margin-left: 0; }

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
  .page-title { font-size: 16px; }
  .header-username { display: none; }
  .header { height: 56px; }
}
</style>

<style>
.user-popover.el-popover {
  padding: 8px !important;
  border-radius: 14px !important;
  border: 1px solid rgba(59, 130, 246, 0.12) !important;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12) !important;
  background: rgba(255, 255, 255, 0.96) !important;
}
</style>
