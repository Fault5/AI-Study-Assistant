<template>
  <div class="teacher-dashboard">
    <!-- 欢迎横幅 -->
    <div class="welcome-banner animate-fade-up">
      <div class="welcome-text">
        <div class="welcome-greeting">{{ greeting }}，{{ authStore.user?.nickname || '老师' }} 👋</div>
        <div class="welcome-sub">您创建的班级学生正在努力学习中</div>
      </div>
      <div class="welcome-deco">📋</div>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="18" class="stats-row">
      <el-col :span="6">
        <div class="stat-card stat-blue animate-fade-up">
          <div class="stat-icon">🏫</div>
          <div class="stat-body">
            <div class="stat-value">{{ stats.myClassCount }}</div>
            <div class="stat-label">我的班级</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-green animate-fade-up">
          <div class="stat-icon">👨‍🎓</div>
          <div class="stat-body">
            <div class="stat-value">{{ stats.totalStudents }}</div>
            <div class="stat-label">学生总数</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-orange animate-fade-up">
          <div class="stat-icon">📝</div>
          <div class="stat-body">
            <div class="stat-value">{{ stats.todayExercises }}</div>
            <div class="stat-label">今日练习</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-purple animate-fade-up">
          <div class="stat-icon">💬</div>
          <div class="stat-body">
            <div class="stat-value">{{ stats.todayQaCount }}</div>
            <div class="stat-label">今日问答</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 班级概况 -->
    <div class="section animate-fade-up">
      <div class="section-header">
        <h3>📊 班级学情概览</h3>
        <el-button type="primary" size="small" @click="$router.push('/teacher/class')">管理班级</el-button>
      </div>

      <el-table :data="stats.classSummary" style="width: 100%" v-if="stats.classSummary && stats.classSummary.length > 0">
        <el-table-column prop="className" label="班级名称" />
        <el-table-column prop="memberCount" label="成员数" width="100" />
        <el-table-column label="今日练习" width="120">
          <template #default="{ row }">
            <span class="stat-num">{{ row.todayExercises }}</span>
          </template>
        </el-table-column>
        <el-table-column label="今日问答" width="120">
          <template #default="{ row }">
            <span class="stat-num">{{ row.todayQaCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="班级错题" width="120">
          <template #default="{ row }">
            <span class="stat-num wrong">{{ row.totalWrongQuestions }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="$router.push(`/teacher/class/${row.classId}`)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else class="empty-table">
        <div class="empty-icon">📋</div>
        <div class="empty-text">暂无班级数据</div>
        <el-button type="primary" @click="$router.push('/teacher/class')">创建班级</el-button>
      </div>
    </div>

    <!-- 快捷入口 -->
    <div class="section animate-fade-up">
      <h3 class="section-title">🔧 快速操作</h3>
      <el-row :gutter="16">
        <el-col :span="6">
          <div class="quick-card" @click="$router.push('/teacher/class')">
            <div class="quick-icon" style="background: linear-gradient(135deg, #2563eb, #60a5fa);">🏫</div>
            <div class="quick-label">班级管理</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="quick-card" @click="$router.push('/teacher/class')">
            <div class="quick-icon" style="background: linear-gradient(135deg, #10b981, #34d399);">👥</div>
            <div class="quick-label">学生列表</div>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getTeacherDashboardApi } from '@/api/dashboard'
import { useAuthStore } from '@/store/auth'

const authStore = useAuthStore()
const stats = ref({
  myClassCount: 0,
  totalStudents: 0,
  todayExercises: 0,
  todayQaCount: 0,
  todayActiveStudents: 0,
  totalWrongQuestionsInClass: 0,
  classSummary: []
})

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6)  return '夜深了'
  if (h < 12) return '早上好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

onMounted(async () => {
  try {
    const res = await getTeacherDashboardApi()
    stats.value = res.data
  } catch (e) {
    // ignore
  }
})
</script>

<style scoped>
.teacher-dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 20px;
}

.welcome-banner {
  background: linear-gradient(135deg, #1e3a5f 0%, #2563eb 50%, #3b82f6 100%);
  border-radius: 20px;
  padding: 28px 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 8px 32px rgba(37, 99, 235, 0.3);
}

.welcome-greeting {
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 6px;
}

.welcome-sub {
  font-size: 14px;
  color: rgba(255,255,255,0.8);
}

.welcome-deco {
  font-size: 56px;
}

/* 统计卡片 */
.stats-row { margin: 0 !important; }

.stat-card {
  border-radius: 18px;
  padding: 24px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
  transition: transform 0.25s, box-shadow 0.25s;
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-blue   { background: linear-gradient(135deg, #2563eb, #60a5fa); box-shadow: 0 6px 24px rgba(37,99,235,0.3); }
.stat-green  { background: linear-gradient(135deg, #10b981, #34d399); box-shadow: 0 6px 24px rgba(16,185,129,0.3); }
.stat-orange { background: linear-gradient(135deg, #f59e0b, #fbbf24); box-shadow: 0 6px 24px rgba(245,158,11,0.3); }
.stat-purple { background: linear-gradient(135deg, #8b5cf6, #a78bfa); box-shadow: 0 6px 24px rgba(139,92,246,0.3); }

.stat-icon {
  font-size: 32px;
}

.stat-value {
  font-size: 36px;
  font-weight: 800;
  color: #fff;
  line-height: 1;
}

.stat-label {
  font-size: 13px;
  color: rgba(255,255,255,0.8);
  font-weight: 500;
}

/* 区块 */
.section {
  background: #fff;
  border-radius: 18px;
  padding: 24px;
  box-shadow: 0 2px 16px rgba(0,0,0,0.06);
  border: 1px solid rgba(99,102,241,0.08);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.section-header h3 {
  margin: 0;
  font-size: 16px;
  color: #1e3a5f;
}

.section-title {
  margin: 0 0 16px 0;
  font-size: 16px;
  color: #1e3a5f;
}

.stat-num {
  font-weight: 700;
  color: #2563eb;
}

.stat-num.wrong {
  color: #ef4444;
}

.empty-table {
  text-align: center;
  padding: 40px;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.empty-text {
  color: #6b7280;
  margin-bottom: 16px;
}

/* 快捷卡片 */
.quick-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #e5e7eb;
  cursor: pointer;
  transition: all 0.22s;
}

.quick-card:hover {
  background: #fff;
  box-shadow: 0 4px 16px rgba(37, 99, 235, 0.12);
  transform: translateY(-2px);
}

.quick-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}

.quick-label {
  font-size: 14px;
  font-weight: 600;
  color: #374151;
}

.animate-fade-up {
  animation: fade-up 0.4s cubic-bezier(0.4,0,0.2,1) both;
}

@keyframes fade-up {
  from { opacity: 0; transform: translateY(16px); }
  to   { opacity: 1; transform: translateY(0); }
}
</style>
