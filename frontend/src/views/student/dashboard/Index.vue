<template>
  <div class="dashboard">
    <!-- 欢迎横幅 -->
    <div class="welcome-banner animate-fade-up">
      <div class="welcome-text">
        <div class="welcome-greeting">{{ greeting }}，{{ authStore.user?.nickname || '同学' }} 👋</div>
        <div class="welcome-sub">今天也要努力学习哦，加油！</div>
      </div>
      <div class="welcome-actions">
        <button
          v-if="!checkedInToday"
          class="check-in-btn"
          :disabled="checkInLoading"
          @click="handleCheckIn"
        >
          <span class="check-in-icon">📍</span>
          <span>{{ checkInLoading ? '打卡中...' : '每日打卡' }}</span>
        </button>
        <div v-else class="checked-in-badge">
          <span>✅ 已打卡</span>
          <span class="streak-text">连续 {{ streakDays }} 天</span>
        </div>
      </div>
      <div class="welcome-deco">📖</div>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <div class="stat-card stat-blue animate-fade-up animate-fade-up-d1">
          <div class="stat-icon">💬</div>
          <div class="stat-body">
            <div class="stat-value" :class="{ 'count-up': mounted }">{{ stats.todayQaCount }}</div>
            <div class="stat-label">今日问答次数</div>
          </div>
          <div class="stat-bg-deco">Q</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-purple animate-fade-up animate-fade-up-d2">
          <div class="stat-icon">✏️</div>
          <div class="stat-body">
            <div class="stat-value">{{ stats.totalExerciseCount }}</div>
            <div class="stat-label">累计练习题数</div>
          </div>
          <div class="stat-bg-deco">E</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card stat-rose animate-fade-up animate-fade-up-d3">
          <div class="stat-icon">🔖</div>
          <div class="stat-body">
            <div class="stat-value">{{ stats.unmasteredWrongCount }}</div>
            <div class="stat-label">待掌握错题</div>
          </div>
          <div class="stat-bg-deco">W</div>
        </div>
      </el-col>
      <el-col :span="6">
        <router-link to="/student/wrong" class="stat-card stat-amber animate-fade-up animate-fade-up-d4" style="text-decoration:none">
          <div class="stat-icon">🔔</div>
          <div class="stat-body">
            <div class="stat-value">{{ stats.dueReviewCount }}</div>
            <div class="stat-label">今日待复习</div>
          </div>
          <div class="stat-bg-deco">R</div>
        </router-link>
      </el-col>
    </el-row>

    <!-- 行动建议 -->
    <div class="actions-section animate-fade-up animate-fade-up-d2">
      <div class="section-head">
        <div>
          <div class="section-title">今日先做什么</div>
          <div class="section-subtitle">根据你的学习状态，先完成最值得现在处理的事项。</div>
        </div>
      </div>
      <div v-if="actionItems.length" class="action-grid">
        <div v-for="(item, index) in actionItems" :key="`${item.path}-${index}`" class="action-card" :class="`action-${item.tone || 'default'}`">
          <div class="action-icon">{{ item.icon }}</div>
          <div class="action-body">
            <div class="action-title">{{ item.title }}</div>
            <div class="action-desc">{{ item.description }}</div>
          </div>
          <router-link :to="item.path" class="action-btn">{{ item.buttonText }} →</router-link>
        </div>
      </div>
      <div v-else class="action-empty">今天的关键任务已经完成，继续保持学习节奏吧。</div>
    </div>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="charts-row animate-fade-up animate-fade-up-d2">
      <!-- 近7天学习趋势折线图 -->
      <el-col :span="14">
        <div class="chart-card">
          <div class="chart-title">📈 近7天学习记录趋势</div>
          <div class="chart-container">
            <canvas ref="lineChart" class="chart-canvas"></canvas>
            <div v-if="!hasStudyData" class="chart-empty">暂无学习记录数据</div>
          </div>
        </div>
      </el-col>
      <!-- 科目练习分布饼图 -->
      <el-col :span="10">
        <div class="chart-card">
          <div class="chart-title">📊 科目练习分布</div>
          <div class="chart-container pie-container">
            <canvas ref="pieChart" class="chart-canvas"></canvas>
            <div v-if="!hasPieData" class="chart-empty">暂无练习数据</div>
            <div v-if="hasPieData" class="pie-legend">
              <div v-for="(item, idx) in stats.subjectExerciseDistribution" :key="item.subjectName" class="legend-item">
                <span class="legend-dot" :style="{ background: pieColors[idx % pieColors.length] }"></span>
                <span class="legend-label">{{ item.subjectName }}</span>
                <span class="legend-val">{{ item.count }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 知识点薄弱分析 -->
    <el-row :gutter="20" class="charts-row animate-fade-up animate-fade-up-d3" v-if="stats.knowledgeRadar && stats.knowledgeRadar.length > 0">
      <el-col :span="24">
        <div class="chart-card">
          <div class="chart-title">🎯 知识点掌握雷达</div>
          <div class="radar-container">
            <canvas ref="radarChart" class="chart-canvas"></canvas>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 签到日历 -->
    <div class="calendar-section animate-fade-up">
      <div class="section-title">📅 本月签到</div>
      <div class="calendar-weekdays">
        <span v-for="w in ['日','一','二','三','四','五','六']" :key="w" class="weekday-label">{{ w }}</span>
      </div>
      <div class="calendar-grid">
        <div v-for="day in calendarDays" :key="day.date || day.day"
             class="calendar-day"
             :class="{ 'checked': day.checked, 'today': day.isToday, 'empty': !day.date }">
          <span v-if="day.date">{{ day.day }}</span>
        </div>
      </div>
      <div class="calendar-legend">
        <span class="legend-item"><span class="legend-dot checked"></span> 已签到</span>
        <span class="legend-item"><span class="legend-dot"></span> 未签到</span>
      </div>
    </div>

    <!-- 快捷入口 -->
    <div class="quick-title animate-fade-up animate-fade-up-d2">快速开始</div>
    <el-row :gutter="16" class="quick-row">
      <el-col :span="6" v-for="(item, i) in shortcuts" :key="item.path">
        <router-link :to="item.path" class="quick-card" :class="`animate-fade-up animate-fade-up-d${i + 1}`">
          <div class="quick-icon" :style="{ background: item.color }">{{ item.icon }}</div>
          <div class="quick-label">{{ item.label }}</div>
          <div class="quick-arrow">→</div>
        </router-link>
      </el-col>
    </el-row>

    <!-- 概览提示 -->
    <div class="overview-card animate-fade-up animate-fade-up-d4">
      <div class="overview-left">
        <div class="overview-title">🎯 学习目标</div>
        <div class="overview-desc">坚持每天练习，善用 AI 问答，积累知识的复利效应正在悄悄发生。</div>
      </div>
      <el-button type="primary" :loading="studyPlanLoading" @click="generateStudyPlan">
        {{ studyPlanLoading ? '生成中...' : '📋 AI 生成本周计划' }}
      </el-button>
    </div>
    <div v-if="studyPlanContent" class="study-plan-card animate-fade-up">
      <div class="study-plan-title">📋 AI 学习计划</div>
      <div class="study-plan-text">{{ studyPlanContent }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../../api/request'
import { getStudentDashboardApi } from '../../../api/dashboard'
import { checkInApi } from '../../../api/studyrecord'
import { useAuthStore } from '../../../store/auth'

const authStore = useAuthStore()
const stats = ref({
  todayQaCount: 0,
  totalExerciseCount: 0,
  unmasteredWrongCount: 0,
  dueReviewCount: 0,
  weeklyStudyTrend: [],
  subjectExerciseDistribution: [],
  knowledgeRadar: [],
  actionItems: [],
  monthlyCheckInDates: []
})
const mounted = ref(false)
const checkedInToday = ref(false)
const streakDays = ref(0)
const checkInLoading = ref(false)
const lineChart = ref(null)
const pieChart = ref(null)
const radarChart = ref(null)
const studyPlanLoading = ref(false)
const studyPlanContent = ref('')

const actionItems = computed(() => stats.value.actionItems || [])

const pieColors = [
  '#6366f1', '#8b5cf6', '#ec4899', '#14b8a6', '#f59e0b'
]

const hasStudyData = computed(() =>
  stats.value.weeklyStudyTrend && stats.value.weeklyStudyTrend.some(d => d.count > 0)
)

const hasPieData = computed(() =>
  stats.value.subjectExerciseDistribution && stats.value.subjectExerciseDistribution.length > 0
)

const calendarDays = computed(() => {
  const now = new Date()
  const year = now.getFullYear()
  const month = now.getMonth()
  const today = now.getDate()
  const firstDay = new Date(year, month, 1).getDay()
  const daysInMonth = new Date(year, month + 1, 0).getDate()
  const checkInSet = new Set(stats.value.monthlyCheckInDates || [])
  const result = []
  for (let i = 0; i < firstDay; i++) {
    result.push({ day: '', date: null, checked: false, isToday: false })
  }
  for (let d = 1; d <= daysInMonth; d++) {
    const mm = String(month + 1).padStart(2, '0')
    const dd = String(d).padStart(2, '0')
    const dateStr = `${year}-${mm}-${dd}`
    result.push({
      day: d,
      date: dateStr,
      checked: checkInSet.has(dateStr),
      isToday: d === today
    })
  }
  return result
})

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6)  return '夜深了'
  if (h < 12) return '早上好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const shortcuts = [
  { path: '/student/qa',       icon: '🤖', label: 'AI 问答',  color: 'linear-gradient(135deg,#6366f1,#818cf8)' },
  { path: '/student/exercise', icon: '📝', label: '练习中心', color: 'linear-gradient(135deg,#8b5cf6,#a78bfa)' },
  { path: '/student/wrong',    icon: '📚', label: '错题本',   color: 'linear-gradient(135deg,#ec4899,#f472b6)' },
  { path: '/student/summary',  icon: '📊', label: '学习总结', color: 'linear-gradient(135deg,#14b8a6,#2dd4bf)' },
]

function drawLineChart(canvas, trend) {
  if (!canvas || !trend || trend.length === 0) return
  const dpr = window.devicePixelRatio || 1
  const rect = canvas.getBoundingClientRect()
  canvas.width = rect.width * dpr
  canvas.height = rect.height * dpr
  const ctx = canvas.getContext('2d')
  ctx.scale(dpr, dpr)

  const W = rect.width
  const H = rect.height
  const padL = 36, padR = 16, padT = 16, padB = 40

  const values = trend.map(d => d.count)
  const labels = trend.map(d => d.date.slice(5)) // MM-DD
  const maxVal = Math.max(...values, 1)

  const chartW = W - padL - padR
  const chartH = H - padT - padB
  const stepX = chartW / (trend.length - 1)

  // Grid lines
  ctx.strokeStyle = 'rgba(99,102,241,0.1)'
  ctx.lineWidth = 1
  const gridLines = 4
  for (let i = 0; i <= gridLines; i++) {
    const y = padT + (chartH / gridLines) * i
    ctx.beginPath()
    ctx.moveTo(padL, y)
    ctx.lineTo(W - padR, y)
    ctx.stroke()

    // Y axis labels
    const val = Math.round(maxVal - (maxVal / gridLines) * i)
    ctx.fillStyle = '#9ca3af'
    ctx.font = '10px sans-serif'
    ctx.textAlign = 'right'
    ctx.fillText(val, padL - 4, y + 4)
  }

  // Gradient fill
  const points = trend.map((d, i) => ({
    x: padL + i * stepX,
    y: padT + chartH - (d.count / maxVal) * chartH
  }))

  const grad = ctx.createLinearGradient(0, padT, 0, padT + chartH)
  grad.addColorStop(0, 'rgba(99,102,241,0.3)')
  grad.addColorStop(1, 'rgba(99,102,241,0)')
  ctx.beginPath()
  ctx.moveTo(points[0].x, padT + chartH)
  ctx.lineTo(points[0].x, points[0].y)
  for (let i = 1; i < points.length; i++) {
    const cpx = (points[i - 1].x + points[i].x) / 2
    ctx.bezierCurveTo(cpx, points[i - 1].y, cpx, points[i].y, points[i].x, points[i].y)
  }
  ctx.lineTo(points[points.length - 1].x, padT + chartH)
  ctx.closePath()
  ctx.fillStyle = grad
  ctx.fill()

  // Line
  ctx.beginPath()
  ctx.moveTo(points[0].x, points[0].y)
  for (let i = 1; i < points.length; i++) {
    const cpx = (points[i - 1].x + points[i].x) / 2
    ctx.bezierCurveTo(cpx, points[i - 1].y, cpx, points[i].y, points[i].x, points[i].y)
  }
  ctx.strokeStyle = '#6366f1'
  ctx.lineWidth = 2.5
  ctx.stroke()

  // Dots
  points.forEach((p, i) => {
    ctx.beginPath()
    ctx.arc(p.x, p.y, 4, 0, Math.PI * 2)
    ctx.fillStyle = '#fff'
    ctx.fill()
    ctx.strokeStyle = '#6366f1'
    ctx.lineWidth = 2
    ctx.stroke()

    // Value label
    if (values[i] > 0) {
      ctx.fillStyle = '#6366f1'
      ctx.font = 'bold 10px sans-serif'
      ctx.textAlign = 'center'
      ctx.fillText(values[i], p.x, p.y - 8)
    }

    // X axis label
    ctx.fillStyle = '#9ca3af'
    ctx.font = '10px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText(labels[i], p.x, H - padB + 16)
  })
}

function drawPieChart(canvas, distribution) {
  if (!canvas || !distribution || distribution.length === 0) return
  const dpr = window.devicePixelRatio || 1
  const rect = canvas.getBoundingClientRect()
  canvas.width = rect.width * dpr
  canvas.height = rect.height * dpr
  const ctx = canvas.getContext('2d')
  ctx.scale(dpr, dpr)

  const W = rect.width
  const H = rect.height
  const cx = W / 2
  const cy = H / 2
  const radius = Math.min(W, H) / 2 - 10

  const total = distribution.reduce((s, d) => s + d.count, 0)
  let startAngle = -Math.PI / 2

  distribution.forEach((item, i) => {
    const slice = (item.count / total) * Math.PI * 2
    ctx.beginPath()
    ctx.moveTo(cx, cy)
    ctx.arc(cx, cy, radius, startAngle, startAngle + slice)
    ctx.closePath()
    ctx.fillStyle = pieColors[i % pieColors.length]
    ctx.fill()
    ctx.strokeStyle = '#fff'
    ctx.lineWidth = 2
    ctx.stroke()
    startAngle += slice
  })

  // Center hole (donut)
  ctx.beginPath()
  ctx.arc(cx, cy, radius * 0.5, 0, Math.PI * 2)
  ctx.fillStyle = '#fff'
  ctx.fill()

  // Center text
  ctx.fillStyle = '#374151'
  ctx.font = 'bold 13px sans-serif'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText('练习分布', cx, cy)
}

function drawRadarChart(canvas, radarData) {
  if (!canvas || !radarData || radarData.length === 0) return
  const dpr = window.devicePixelRatio || 1
  const rect = canvas.getBoundingClientRect()
  canvas.width = rect.width * dpr
  canvas.height = rect.height * dpr
  const ctx = canvas.getContext('2d')
  ctx.scale(dpr, dpr)

  const W = rect.width
  const H = rect.height
  const cx = W / 2
  const cy = H / 2
  const radius = Math.min(W, H) / 2 - 40
  const n = radarData.length
  const maxVal = Math.max(...radarData.map(d => d.masterRate || 0), 1)
  const angleStep = (Math.PI * 2) / n

  // Draw grid
  for (let level = 1; level <= 5; level++) {
    const r = (radius * level) / 5
    ctx.beginPath()
    for (let i = 0; i <= n; i++) {
      const angle = -Math.PI / 2 + angleStep * (i % n)
      const x = cx + r * Math.cos(angle)
      const y = cy + r * Math.sin(angle)
      if (i === 0) ctx.moveTo(x, y)
      else ctx.lineTo(x, y)
    }
    ctx.closePath()
    ctx.strokeStyle = '#e5e7eb'
    ctx.lineWidth = 1
    ctx.stroke()
  }

  // Draw axes
  for (let i = 0; i < n; i++) {
    const angle = -Math.PI / 2 + angleStep * i
    ctx.beginPath()
    ctx.moveTo(cx, cy)
    ctx.lineTo(cx + radius * Math.cos(angle), cy + radius * Math.sin(angle))
    ctx.strokeStyle = '#d1d5db'
    ctx.stroke()
  }

  // Draw data
  ctx.beginPath()
  for (let i = 0; i <= n; i++) {
    const idx = i % n
    const angle = -Math.PI / 2 + angleStep * idx
    const val = (radarData[idx].masterRate || 0) / maxVal
    const r = radius * val
    const x = cx + r * Math.cos(angle)
    const y = cy + r * Math.sin(angle)
    if (i === 0) ctx.moveTo(x, y)
    else ctx.lineTo(x, y)
  }
  ctx.closePath()
  ctx.fillStyle = 'rgba(99, 102, 241, 0.2)'
  ctx.fill()
  ctx.strokeStyle = '#6366f1'
  ctx.lineWidth = 2
  ctx.stroke()

  // Draw labels
  ctx.fillStyle = '#374151'
  ctx.font = '12px sans-serif'
  ctx.textAlign = 'center'
  for (let i = 0; i < n; i++) {
    const angle = -Math.PI / 2 + angleStep * i
    const x = cx + (radius + 20) * Math.cos(angle)
    const y = cy + (radius + 20) * Math.sin(angle)
    ctx.fillText(radarData[i].subjectName || '', x, y + 4)
  }
}

async function generateStudyPlan() {
  studyPlanLoading.value = true
  try {
    const res = await request.post('/dashboard/student/study-plan')
    studyPlanContent.value = res.data
  } catch (e) {
    ElMessage.error('生成学习计划失败')
  } finally {
    studyPlanLoading.value = false
  }
}

async function loadDashboard() {
  try {
    const res = await getStudentDashboardApi()
    stats.value = res.data
    checkedInToday.value = !!res.data?.checkedInToday
    streakDays.value = res.data?.streakDays ?? 0
    await nextTick()
    drawLineChart(lineChart.value, stats.value.weeklyStudyTrend)
    drawPieChart(pieChart.value, stats.value.subjectExerciseDistribution)
    drawRadarChart(radarChart.value, stats.value.knowledgeRadar)
  } catch (e) {
    ElMessage.error(e?.message || '加载首页数据失败')
    throw e
  }
}

async function handleCheckIn() {
  if (checkInLoading.value || checkedInToday.value) {
    return
  }

  checkInLoading.value = true
  try {
    const res = await checkInApi()
    const data = res.data || {}
    checkedInToday.value = data.checkedInToday ?? true
    streakDays.value = data.streakDays ?? streakDays.value
    ElMessage.success(data.message || '打卡成功！')
    await loadDashboard()
  } catch (e) {
    ElMessage.error('打卡失败，请稍后重试')
  } finally {
    checkInLoading.value = false
  }
}

onMounted(async () => {
  mounted.value = true
  await loadDashboard()
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 欢迎横幅 */
.welcome-banner {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 50%, #a78bfa 100%);
  border-radius: 20px;
  padding: 28px 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 8px 32px rgba(99, 102, 241, 0.3);
  position: relative;
  overflow: hidden;
}

.welcome-banner::before {
  content: '';
  position: absolute;
  top: -40px;
  right: -40px;
  width: 180px;
  height: 180px;
  border-radius: 50%;
  background: rgba(255,255,255,0.08);
}

.welcome-banner::after {
  content: '';
  position: absolute;
  bottom: -60px;
  right: 80px;
  width: 140px;
  height: 140px;
  border-radius: 50%;
  background: rgba(255,255,255,0.05);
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

.welcome-actions {
  position: relative;
  z-index: 1;
  margin-left: auto;
  margin-right: 20px;
}

.check-in-btn,
.checked-in-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 42px;
  padding: 0 16px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 700;
}

.check-in-btn {
  border: none;
  background: rgba(255,255,255,0.18);
  color: #fff;
  box-shadow: 0 8px 24px rgba(79, 70, 229, 0.24);
  backdrop-filter: blur(10px);
  cursor: pointer;
  transition: transform 0.2s, background 0.2s, opacity 0.2s;
}

.check-in-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  background: rgba(255,255,255,0.24);
}

.check-in-btn:disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.check-in-icon {
  font-size: 14px;
}

.checked-in-badge {
  background: rgba(255,255,255,0.18);
  color: #fff;
  box-shadow: inset 0 0 0 1px rgba(255,255,255,0.15);
  backdrop-filter: blur(10px);
}

.streak-text {
  color: rgba(255,255,255,0.85);
}

.welcome-deco {
  font-size: 56px;
  position: relative;
  z-index: 1;
  animation: float 3s ease-in-out infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50%       { transform: translateY(-8px); }
}

/* 统计卡片 */
.stats-row { margin: 0 !important; }

.stat-card {
  border-radius: 18px;
  padding: 24px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
  position: relative;
  overflow: hidden;
  cursor: default;
  transition: transform 0.25s, box-shadow 0.25s;
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-blue   { background: linear-gradient(135deg, #6366f1, #818cf8); box-shadow: 0 6px 24px rgba(99,102,241,0.3); }
.stat-purple { background: linear-gradient(135deg, #8b5cf6, #a78bfa); box-shadow: 0 6px 24px rgba(139,92,246,0.3); }
.stat-rose   { background: linear-gradient(135deg, #ec4899, #f472b6); box-shadow: 0 6px 24px rgba(236,72,153,0.3); }
.stat-amber  { background: linear-gradient(135deg, #f59e0b, #fbbf24); box-shadow: 0 6px 24px rgba(245,158,11,0.3); cursor: pointer; }

.stat-icon {
  font-size: 32px;
  position: relative;
  z-index: 1;
}

.stat-body {
  position: relative;
  z-index: 1;
}

.stat-value {
  font-size: 36px;
  font-weight: 800;
  color: #fff;
  line-height: 1;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 13px;
  color: rgba(255,255,255,0.8);
  font-weight: 500;
}

.stat-bg-deco {
  position: absolute;
  right: 16px;
  bottom: -10px;
  font-size: 80px;
  font-weight: 900;
  color: rgba(255,255,255,0.12);
  line-height: 1;
  pointer-events: none;
  font-family: 'Georgia', serif;
}

/* 图表区域 */
.actions-section {
  background: #fff;
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 2px 16px rgba(99,102,241,0.08);
  border: 1px solid rgba(99,102,241,0.08);
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.section-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e1b4b;
}

.section-subtitle {
  margin-top: 6px;
  font-size: 13px;
  color: #6b7280;
}

.action-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.action-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 184px;
  padding: 18px;
  border-radius: 16px;
  border: 1px solid rgba(99,102,241,0.12);
  background: linear-gradient(180deg, #ffffff 0%, #f8faff 100%);
}

.action-primary {
  border-color: rgba(99,102,241,0.18);
  box-shadow: 0 10px 24px rgba(99,102,241,0.1);
}

.action-warning {
  border-color: rgba(245,158,11,0.22);
  box-shadow: 0 10px 24px rgba(245,158,11,0.1);
}

.action-success {
  border-color: rgba(20,184,166,0.22);
  box-shadow: 0 10px 24px rgba(20,184,166,0.1);
}

.action-default {
  border-color: rgba(148,163,184,0.18);
  box-shadow: 0 10px 24px rgba(148,163,184,0.08);
}

.action-icon {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  background: rgba(255,255,255,0.9);
  box-shadow: inset 0 0 0 1px rgba(99,102,241,0.08);
}

.action-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.action-title {
  font-size: 15px;
  font-weight: 700;
  color: #1f2937;
}

.action-desc {
  font-size: 13px;
  line-height: 1.7;
  color: #6b7280;
}

.action-btn {
  align-self: flex-start;
  padding: 10px 16px;
  border-radius: 10px;
  background: #111827;
  color: #fff;
  text-decoration: none;
  font-size: 13px;
  font-weight: 600;
  transition: transform 0.2s, box-shadow 0.2s;
}

.action-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 20px rgba(17,24,39,0.16);
}

.action-empty {
  padding: 28px 0 12px;
  text-align: center;
  color: #6b7280;
  font-size: 13px;
}

.charts-row { margin: 0 !important; }

.chart-card {
  background: #fff;
  border-radius: 18px;
  padding: 20px;
  box-shadow: 0 2px 16px rgba(99,102,241,0.08);
  border: 1px solid rgba(99,102,241,0.08);
  height: 100%;
}

.chart-title {
  font-size: 15px;
  font-weight: 700;
  color: #1e1b4b;
  margin-bottom: 14px;
}

.chart-container {
  position: relative;
  width: 100%;
  height: 200px;
}

.pie-container {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 200px;
}

.chart-canvas {
  display: block;
  width: 100%;
  height: 100%;
}

.radar-container {
  width: 100%;
  height: 320px;
}

.radar-container .chart-canvas {
  width: 100%;
  height: 100%;
}

.study-plan-card {
  background: #fff;
  border-radius: 16px;
  padding: 20px 24px;
  box-shadow: 0 2px 16px rgba(99,102,241,0.08);
  border: 1px solid rgba(99,102,241,0.08);
}

.study-plan-title {
  font-size: 15px;
  font-weight: 700;
  color: #1e1b4b;
  margin-bottom: 12px;
}

.study-plan-text {
  font-size: 14px;
  color: #374151;
  line-height: 1.8;
  white-space: pre-wrap;
}

.pie-container .chart-canvas {
  width: 140px;
  min-width: 140px;
  height: 140px;
}

.chart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 13px;
}

.pie-legend {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow: hidden;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.legend-label {
  flex: 1;
  color: #374151;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.legend-val {
  color: #6b7280;
  font-weight: 600;
  flex-shrink: 0;
}

/* 签到日历 */
.calendar-section {
  background: #fff;
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 2px 16px rgba(99,102,241,0.08);
  border: 1px solid rgba(99,102,241,0.08);
}

.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
  max-width: 350px;
  margin-bottom: 4px;
}

.weekday-label {
  width: 36px;
  text-align: center;
  font-size: 11px;
  font-weight: 600;
  color: #94a3b8;
  padding: 4px 0;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
  max-width: 350px;
}

.calendar-day {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  font-size: 12px;
  color: #94a3b8;
  background: #f1f5f9;
}

.calendar-day.checked {
  background: #6366f1;
  color: #fff;
  font-weight: 600;
}

.calendar-day.today {
  border: 2px solid #6366f1;
}

.calendar-day.empty {
  background: transparent;
}

.calendar-legend {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 12px;
  font-size: 12px;
  color: #6b7280;
}

.calendar-legend .legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.calendar-legend .legend-dot {
  width: 12px;
  height: 12px;
  border-radius: 4px;
  background: #f1f5f9;
}

.calendar-legend .legend-dot.checked {
  background: #6366f1;
}

/* 快捷入口 */
.quick-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e1b4b;
  margin-bottom: -8px;
}

.quick-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  background: #fff;
  border-radius: 16px;
  border: 1px solid rgba(99,102,241,0.1);
  box-shadow: 0 2px 12px rgba(99,102,241,0.07);
  text-decoration: none;
  transition: all 0.22s cubic-bezier(0.4,0,0.2,1);
  cursor: pointer;
  position: relative;
  overflow: hidden;
}

.quick-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 28px rgba(99,102,241,0.18);
  border-color: rgba(99,102,241,0.25);
}

.quick-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(0,0,0,0.15);
}

.quick-label {
  flex: 1;
  font-size: 14px;
  font-weight: 600;
  color: #374151;
}

.quick-arrow {
  font-size: 16px;
  color: #9ca3af;
  transition: transform 0.2s, color 0.2s;
}

.quick-card:hover .quick-arrow {
  transform: translateX(4px);
  color: #6366f1;
}

/* 概览提示 */
.overview-card {
  background: linear-gradient(135deg, #f0f9ff, #e0f2fe);
  border: 1px solid rgba(14,165,233,0.2);
  border-radius: 16px;
  padding: 20px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.overview-title {
  font-size: 15px;
  font-weight: 700;
  color: #0c4a6e;
  margin-bottom: 6px;
}

.overview-desc {
  font-size: 13px;
  color: #0369a1;
  line-height: 1.6;
}

.overview-btn {
  flex-shrink: 0;
  padding: 10px 20px;
  background: linear-gradient(135deg, #0ea5e9, #38bdf8);
  color: #fff;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
  box-shadow: 0 4px 12px rgba(14,165,233,0.3);
  transition: all 0.2s;
  white-space: nowrap;
}

.overview-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(14,165,233,0.4);
}
</style>
