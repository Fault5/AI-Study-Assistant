<template>
  <div class="admin-dashboard">
    <el-row :gutter="18" class="animate-fade-up">
      <el-col :span="4" v-for="(card, i) in statCards" :key="card.label">
        <div class="stat-card" :class="{ 'is-clickable': card.link }" :style="{ '--delay': i * 0.07 + 's', '--glow': card.glow }" @click="card.link && $router.push(card.link)">
          <div class="stat-card-icon" :style="{ background: card.gradient }">{{ card.icon }}</div>
          <div class="stat-card-body">
            <div class="stat-card-value">{{ card.value }}</div>
            <div class="stat-card-label">{{ card.label }}</div>
          </div>
          <div class="stat-card-trend" v-if="card.sub">{{ card.sub }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="18" style="margin-top: 20px;">
      <el-col :span="10">
        <div class="panel animate-fade-up" style="animation-delay: 0.1s">
          <div class="panel-header">
            <span class="panel-title">📈 学习活动分布</span>
            <span class="panel-sub">累计全站</span>
          </div>

          <div class="donut-wrap">
            <svg viewBox="0 0 120 120" class="donut-svg">
              <circle cx="60" cy="60" r="46" fill="none" stroke="#e2e8f0" stroke-width="12" />
              <circle
                cx="60" cy="60" r="46"
                fill="none"
                stroke="#14b8a6"
                stroke-width="12"
                stroke-linecap="round"
                :stroke-dasharray="`${summaryArc} ${circumference}`"
                :stroke-dashoffset="-(qaArc + exerciseArc + documentArc)"
                transform="rotate(-90 60 60)"
                class="donut-arc"
              />
              <circle
                cx="60" cy="60" r="46"
                fill="none"
                stroke="#f59e0b"
                stroke-width="12"
                stroke-linecap="round"
                :stroke-dasharray="`${documentArc} ${circumference}`"
                :stroke-dashoffset="-(qaArc + exerciseArc)"
                transform="rotate(-90 60 60)"
                class="donut-arc"
              />
              <circle
                cx="60" cy="60" r="46"
                fill="none"
                stroke="#818cf8"
                stroke-width="12"
                stroke-linecap="round"
                :stroke-dasharray="`${exerciseArc} ${circumference}`"
                :stroke-dashoffset="-(qaArc)"
                transform="rotate(-90 60 60)"
                class="donut-arc"
              />
              <circle
                cx="60" cy="60" r="46"
                fill="none"
                stroke="#6366f1"
                stroke-width="12"
                stroke-linecap="round"
                :stroke-dasharray="`${qaArc} ${circumference}`"
                stroke-dashoffset="0"
                transform="rotate(-90 60 60)"
                class="donut-arc"
              />
              <text x="60" y="55" text-anchor="middle" class="donut-center-val">{{ totalActivity }}</text>
              <text x="60" y="69" text-anchor="middle" class="donut-center-label">学习动作</text>
            </svg>

            <div class="donut-legend">
              <div class="legend-item">
                <span class="legend-dot" style="background:#6366f1"></span>
                <div>
                  <div class="legend-name">AI 问答</div>
                  <div class="legend-val">{{ stats.totalQaCount }} 次</div>
                </div>
              </div>
              <div class="legend-item">
                <span class="legend-dot" style="background:#818cf8"></span>
                <div>
                  <div class="legend-name">练习</div>
                  <div class="legend-val">{{ stats.totalExerciseCount }} 场</div>
                </div>
              </div>
              <div class="legend-item">
                <span class="legend-dot" style="background:#f59e0b"></span>
                <div>
                  <div class="legend-name">文档学习</div>
                  <div class="legend-val">{{ stats.totalDocumentCount }} 次</div>
                </div>
              </div>
              <div class="legend-item">
                <span class="legend-dot" style="background:#14b8a6"></span>
                <div>
                  <div class="legend-name">学习总结</div>
                  <div class="legend-val">{{ stats.totalSummaryCount }} 份</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-col>

      <el-col :span="14">
        <div class="panel animate-fade-up" style="animation-delay: 0.15s; height: 100%;">
          <div class="panel-header">
            <span class="panel-title">🔥 今日平台脉搏</span>
            <span class="panel-sub">{{ todayDateStr }}</span>
          </div>

          <div class="bar-list">
            <div class="bar-row" v-for="bar in barItems" :key="bar.label">
              <div class="bar-meta">
                <span class="bar-icon">{{ bar.icon }}</span>
                <span class="bar-label">{{ bar.label }}</span>
                <span class="bar-val">{{ bar.value }}</span>
              </div>
              <div class="bar-track">
                <div
                  class="bar-fill"
                  :style="{ width: bar.pct + '%', background: bar.color }"
                />
              </div>
            </div>
          </div>

          <div class="active-banner">
            <div class="active-inner">
              <span class="active-num">{{ stats.activeUsersToday }}</span>
              <span class="active-label">今日活跃用户</span>
            </div>
            <span class="active-emoji">👤</span>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="18" style="margin-top: 20px;">
      <el-col :span="12">
        <div class="panel animate-fade-up" style="animation-delay: 0.2s; height: 100%;">
          <div class="panel-header">
            <span class="panel-title">🚦 学习闭环漏斗</span>
            <span class="panel-sub">今日转化情况</span>
          </div>
          <div class="funnel-list">
            <div v-for="item in funnelItems" :key="item.label" class="funnel-row">
              <div class="funnel-head">
                <div class="funnel-title-wrap">
                  <span class="funnel-icon">{{ item.icon }}</span>
                  <span class="funnel-label">{{ item.label }}</span>
                </div>
                <div class="funnel-right">
                  <span class="funnel-value">{{ item.value }}</span>
                  <span class="funnel-rate">{{ item.rateText }}</span>
                </div>
              </div>
              <div class="funnel-track">
                <div class="funnel-fill" :style="{ width: item.pct + '%', background: item.color }"></div>
              </div>
            </div>
          </div>
        </div>
      </el-col>

      <el-col :span="12">
        <div class="panel animate-fade-up" style="animation-delay: 0.25s; height: 100%;">
          <div class="panel-header">
            <span class="panel-title">🧭 运营关注点</span>
            <span class="panel-sub">基于当前数据</span>
          </div>
          <div class="insight-list">
            <div v-for="item in insightItems" :key="item.title" class="insight-card" :class="`insight-${item.tone}`">
              <div class="insight-top">
                <span class="insight-icon">{{ item.icon }}</span>
                <span class="insight-chip">{{ item.chip }}</span>
              </div>
              <div class="insight-title">{{ item.title }}</div>
              <div class="insight-desc">{{ item.desc }}</div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="18" style="margin-top: 20px;">
      <el-col :span="6">
        <div class="info-card animate-fade-up" style="animation-delay: 0.3s; --accent: #6366f1">
          <div class="info-icon">👥</div>
          <div class="info-body">
            <div class="info-title">用户分布</div>
            <div class="info-value-row">
              <span class="info-badge blue">学生 {{ stats.studentCount }}</span>
              <span class="info-badge green">老师 {{ stats.teacherCount }}</span>
              <span class="info-badge red">管理员 {{ stats.adminCount }}</span>
            </div>
            <div class="info-desc">平台用户角色分布</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="info-card animate-fade-up" style="animation-delay: 0.35s; --accent: #2563eb">
          <div class="info-icon">🏫</div>
          <div class="info-body">
            <div class="info-title">班级数据</div>
            <div class="info-value">{{ stats.totalClasses }} <span class="info-unit">个班级</span> / {{ stats.totalClassMembers }} <span class="info-unit">名成员</span></div>
            <div class="info-desc">平台班级总数及成员数</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="info-card animate-fade-up" style="animation-delay: 0.4s; --accent: #ec4899">
          <div class="info-icon">📨</div>
          <div class="info-body">
            <div class="info-title">消息统计</div>
            <div class="info-value">{{ stats.totalMessages }} <span class="info-unit">条</span></div>
            <div class="info-desc">平台累计消息 / 今日 {{ stats.todayMessages }} 条</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="info-card animate-fade-up" style="animation-delay: 0.45s; --accent: #f59e0b">
          <div class="info-icon">🏆</div>
          <div class="info-body">
            <div class="info-title">成就统计</div>
            <div class="info-value">{{ stats.totalAchievements }} <span class="info-unit">个</span></div>
            <div class="info-desc">全平台成就总数</div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getAdminDashboardApi } from '../../../api/dashboard'

const stats = ref({
  totalUsers: 0, studentCount: 0, teacherCount: 0, adminCount: 0,
  enabledModels: 0,
  todayQaCount: 0, todayExerciseCount: 0, todayDocumentCount: 0, todaySummaryCount: 0,
  totalQaCount: 0, totalExerciseCount: 0, totalDocumentCount: 0, totalSummaryCount: 0,
  activeUsersToday: 0, totalWrongQuestions: 0,
  totalClasses: 0, totalClassMembers: 0,
  todayMessages: 0, totalMessages: 0,
  totalAchievements: 0
})

onMounted(async () => {
  try {
    const res = await getAdminDashboardApi()
    stats.value = res.data
  } catch (e) { /* ignore */ }
})

const todayDateStr = computed(() => {
  return new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'short' })
})

const statCards = computed(() => [
  { icon: '👥', label: '总用户数', value: stats.value.totalUsers, gradient: 'linear-gradient(135deg,#6366f1,#818cf8)', glow: 'rgba(99,102,241,0.3)', sub: `${stats.value.studentCount}学生/${stats.value.teacherCount}老师`, link: '/admin/users' },
  { icon: '🏫', label: '班级总数', value: stats.value.totalClasses, gradient: 'linear-gradient(135deg,#2563eb,#60a5fa)', glow: 'rgba(37,99,235,0.3)', sub: `${stats.value.totalClassMembers}名成员`, link: '/admin/class' },
  { icon: '💬', label: '今日问答', value: stats.value.todayQaCount, gradient: 'linear-gradient(135deg,#0ea5e9,#38bdf8)', glow: 'rgba(14,165,233,0.3)', sub: '次' },
  { icon: '📝', label: '今日练习', value: stats.value.todayExerciseCount, gradient: 'linear-gradient(135deg,#10b981,#34d399)', glow: 'rgba(16,185,129,0.3)', sub: '场' },
  { icon: '📄', label: '今日文档', value: stats.value.todayDocumentCount, gradient: 'linear-gradient(135deg,#f59e0b,#fbbf24)', glow: 'rgba(245,158,11,0.3)', sub: '次' },
  { icon: '📊', label: '今日总结', value: stats.value.todaySummaryCount, gradient: 'linear-gradient(135deg,#14b8a6,#5eead4)', glow: 'rgba(20,184,166,0.3)', sub: '份' },
])

const circumference = computed(() => 2 * Math.PI * 46)
const totalActivity = computed(() => stats.value.totalQaCount + stats.value.totalExerciseCount + stats.value.totalDocumentCount + stats.value.totalSummaryCount)
const qaArc = computed(() => totalActivity.value === 0 ? 0 : (stats.value.totalQaCount / totalActivity.value) * circumference.value)
const exerciseArc = computed(() => totalActivity.value === 0 ? 0 : (stats.value.totalExerciseCount / totalActivity.value) * circumference.value)
const documentArc = computed(() => totalActivity.value === 0 ? 0 : (stats.value.totalDocumentCount / totalActivity.value) * circumference.value)
const summaryArc = computed(() => totalActivity.value === 0 ? 0 : (stats.value.totalSummaryCount / totalActivity.value) * circumference.value)

const maxToday = computed(() => Math.max(stats.value.todayQaCount, stats.value.todayExerciseCount, stats.value.todayDocumentCount, stats.value.todaySummaryCount, 1))
const barItems = computed(() => [
  {
    icon: '💬', label: 'AI 问答次数', value: stats.value.todayQaCount,
    pct: (stats.value.todayQaCount / maxToday.value) * 100,
    color: 'linear-gradient(90deg,#6366f1,#a5b4fc)'
  },
  {
    icon: '📝', label: '练习场次', value: stats.value.todayExerciseCount,
    pct: (stats.value.todayExerciseCount / maxToday.value) * 100,
    color: 'linear-gradient(90deg,#10b981,#6ee7b7)'
  },
  {
    icon: '📄', label: '文档学习', value: stats.value.todayDocumentCount,
    pct: (stats.value.todayDocumentCount / maxToday.value) * 100,
    color: 'linear-gradient(90deg,#f59e0b,#fcd34d)'
  },
  {
    icon: '📊', label: '学习总结', value: stats.value.todaySummaryCount,
    pct: (stats.value.todaySummaryCount / maxToday.value) * 100,
    color: 'linear-gradient(90deg,#14b8a6,#99f6e4)'
  }
])

const safeRate = (value, base) => {
  if (!base) return '0%'
  return `${Math.round((value / base) * 100)}%`
}

const funnelItems = computed(() => {
  const active = stats.value.activeUsersToday
  const qa = stats.value.todayQaCount
  const exercise = stats.value.todayExerciseCount
  const document = stats.value.todayDocumentCount
  const summary = stats.value.todaySummaryCount
  const maxValue = Math.max(active, qa, exercise, document, summary, 1)
  return [
    { icon: '👤', label: '活跃用户', value: active, rateText: '基线', pct: (active / maxValue) * 100, color: 'linear-gradient(90deg,#64748b,#cbd5e1)' },
    { icon: '💬', label: '发起问答', value: qa, rateText: `占活跃 ${safeRate(qa, active)}`, pct: (qa / maxValue) * 100, color: 'linear-gradient(90deg,#6366f1,#a5b4fc)' },
    { icon: '📝', label: '完成练习', value: exercise, rateText: `占问答 ${safeRate(exercise, qa)}`, pct: (exercise / maxValue) * 100, color: 'linear-gradient(90deg,#8b5cf6,#c4b5fd)' },
    { icon: '📄', label: '文档学习', value: document, rateText: `占活跃 ${safeRate(document, active)}`, pct: (document / maxValue) * 100, color: 'linear-gradient(90deg,#f59e0b,#fde68a)' },
    { icon: '📊', label: '沉淀总结', value: summary, rateText: `占练习 ${safeRate(summary, exercise)}`, pct: (summary / maxValue) * 100, color: 'linear-gradient(90deg,#14b8a6,#99f6e4)' }
  ]
})

const insightItems = computed(() => {
  const totalLearningActions = totalActivity.value
  const summaryCoverage = safeRate(stats.value.totalSummaryCount, Math.max(stats.value.totalExerciseCount, 1))
  return [
    {
      icon: '🔍',
      chip: '活跃度',
      title: stats.value.activeUsersToday > 0 ? '今日平台已有学习活跃' : '今日活跃度偏低',
      desc: stats.value.activeUsersToday > 0
        ? `今天共有 ${stats.value.activeUsersToday} 位用户产生学习行为，可继续关注练习与总结转化。`
        : '还没有检测到今日学习活跃，建议优先检查首页入口和提醒链路。',
      tone: stats.value.activeUsersToday > 0 ? 'primary' : 'warning'
    },
    {
      icon: '🧩',
      chip: '闭环度',
      title: stats.value.todaySummaryCount > 0 ? '已有用户完成学习沉淀' : '总结转化仍可继续加强',
      desc: stats.value.todaySummaryCount > 0
        ? `今日已生成 ${stats.value.todaySummaryCount} 份总结，说明学习闭环开始形成。`
        : '今天还没有形成明显的总结沉淀，可继续优化练习后到总结页的引导。',
      tone: stats.value.todaySummaryCount > 0 ? 'success' : 'warning'
    },
    {
      icon: '📚',
      chip: '内容面',
      title: stats.value.totalDocumentCount > 0 ? '文档学习入口已被实际使用' : '文档学习入口待激活',
      desc: stats.value.totalDocumentCount > 0
        ? `累计文档学习 ${stats.value.totalDocumentCount} 次，总学习动作 ${totalLearningActions} 次，总结覆盖参考 ${summaryCoverage}。`
        : '暂未看到文档学习沉淀，建议继续观察上传与摘要生成后的跳转使用情况。',
      tone: stats.value.totalDocumentCount > 0 ? 'success' : 'default'
    }
  ]
})
</script>

<style scoped>
.admin-dashboard { display: flex; flex-direction: column; gap: 0; }

.stat-card {
  background: #fff;
  border-radius: 18px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 14px;
  border: 1px solid rgba(99,102,241,0.08);
  box-shadow: 0 2px 16px rgba(0,0,0,0.06);
  animation: fade-up 0.4s cubic-bezier(0.4,0,0.2,1) var(--delay, 0s) both;
  transition: transform 0.22s, box-shadow 0.22s;
  position: relative;
  overflow: hidden;
}

.stat-card::after {
  content: '';
  position: absolute;
  top: -20px; right: -20px;
  width: 80px; height: 80px;
  border-radius: 50%;
  background: var(--glow, rgba(99,102,241,0.15));
  filter: blur(20px);
  pointer-events: none;
}

.stat-card.is-clickable { cursor: pointer; }
.stat-card:hover { transform: translateY(-3px); box-shadow: 0 10px 28px rgba(0,0,0,0.1); }

.stat-card-icon {
  width: 52px; height: 52px;
  border-radius: 14px;
  display: flex; align-items: center; justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
  box-shadow: 0 4px 14px rgba(0,0,0,0.15);
}

.stat-card-body { flex: 1; }
.stat-card-value { font-size: 30px; font-weight: 800; color: #0f172a; line-height: 1; }
.stat-card-label { font-size: 13px; color: #64748b; margin-top: 4px; font-weight: 500; }
.stat-card-trend { font-size: 12px; color: #94a3b8; align-self: flex-end; }

.panel {
  background: #fff;
  border-radius: 18px;
  padding: 20px;
  border: 1px solid rgba(99,102,241,0.08);
  box-shadow: 0 2px 16px rgba(0,0,0,0.06);
  animation: fade-up 0.4s cubic-bezier(0.4,0,0.2,1) both;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.panel-title { font-size: 15px; font-weight: 700; color: #0f172a; }
.panel-sub { font-size: 12px; color: #94a3b8; }

.donut-wrap {
  display: flex;
  align-items: center;
  gap: 24px;
}

.donut-svg { width: 140px; height: 140px; flex-shrink: 0; }
.donut-arc { transition: stroke-dasharray 0.8s cubic-bezier(0.4,0,0.2,1); }
.donut-center-val { font-size: 18px; font-weight: 800; fill: #0f172a; font-family: inherit; }
.donut-center-label { font-size: 8px; fill: #94a3b8; font-family: inherit; }
.donut-legend { display: flex; flex-direction: column; gap: 14px; }
.legend-item { display: flex; align-items: flex-start; gap: 10px; }
.legend-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; margin-top: 3px; }
.legend-name { font-size: 13px; color: #475569; font-weight: 500; }
.legend-val { font-size: 16px; font-weight: 700; color: #0f172a; margin-top: 1px; }

.bar-list { display: flex; flex-direction: column; gap: 16px; margin-bottom: 18px; }
.bar-meta { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.bar-icon { font-size: 16px; }
.bar-label { font-size: 13px; color: #475569; font-weight: 500; flex: 1; }
.bar-val { font-size: 14px; font-weight: 700; color: #0f172a; }
.bar-track { height: 8px; background: #f1f5f9; border-radius: 4px; overflow: hidden; }
.bar-fill { height: 100%; border-radius: 4px; transition: width 0.8s cubic-bezier(0.4,0,0.2,1); min-width: 4px; }

.active-banner {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border-radius: 14px;
  padding: 14px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 4px;
}

.active-inner { display: flex; align-items: baseline; gap: 8px; }
.active-num { font-size: 32px; font-weight: 800; color: #fff; }
.active-label { font-size: 13px; color: rgba(255,255,255,0.8); }
.active-emoji { font-size: 32px; }

.funnel-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.funnel-row {
  padding: 14px;
  border-radius: 14px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}

.funnel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.funnel-title-wrap,
.funnel-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.funnel-icon { font-size: 16px; }
.funnel-label { font-size: 13px; font-weight: 600; color: #334155; }
.funnel-value { font-size: 16px; font-weight: 700; color: #0f172a; }
.funnel-rate { font-size: 12px; color: #64748b; }
.funnel-track { height: 8px; border-radius: 999px; background: #e2e8f0; overflow: hidden; }
.funnel-fill { height: 100%; border-radius: 999px; transition: width 0.8s ease; min-width: 4px; }

.insight-list {
  display: grid;
  grid-template-columns: 1fr;
  gap: 14px;
}

.insight-card {
  border-radius: 16px;
  padding: 16px;
  border: 1px solid #e2e8f0;
  background: #fff;
}

.insight-primary { background: linear-gradient(135deg, #eef2ff, #f8fafc); }
.insight-success { background: linear-gradient(135deg, #ecfeff, #f0fdf4); }
.insight-warning { background: linear-gradient(135deg, #fff7ed, #fefce8); }
.insight-default { background: linear-gradient(135deg, #f8fafc, #ffffff); }

.insight-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.insight-icon { font-size: 18px; }
.insight-chip {
  font-size: 11px;
  color: #475569;
  background: rgba(255,255,255,0.8);
  padding: 4px 8px;
  border-radius: 999px;
}

.insight-title { font-size: 15px; font-weight: 700; color: #0f172a; margin-bottom: 6px; }
.insight-desc { font-size: 13px; line-height: 1.7; color: #475569; }

.info-card {
  background: #fff;
  border-radius: 18px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  border: 1px solid rgba(99,102,241,0.08);
  border-left: 4px solid var(--accent, #6366f1);
  box-shadow: 0 2px 16px rgba(0,0,0,0.05);
  animation: fade-up 0.4s cubic-bezier(0.4,0,0.2,1) both;
  transition: transform 0.22s, box-shadow 0.22s;
}

.info-card:hover { transform: translateY(-3px); box-shadow: 0 8px 24px rgba(0,0,0,0.1); }
.info-icon { font-size: 32px; }
.info-title { font-size: 13px; color: #64748b; font-weight: 500; }
.info-value { font-size: 26px; font-weight: 800; color: #0f172a; margin: 2px 0; }
.info-value-row { display: flex; gap: 8px; flex-wrap: wrap; margin: 4px 0; }
.info-unit { font-size: 14px; font-weight: 500; color: #94a3b8; }
.info-badge { font-size: 12px; font-weight: 600; padding: 2px 8px; border-radius: 6px; }
.info-badge.blue { background: #eff6ff; color: #2563eb; }
.info-badge.green { background: #f0fdf4; color: #16a34a; }
.info-badge.red { background: #fef2f2; color: #dc2626; }
.info-desc { font-size: 12px; color: #94a3b8; }

@keyframes fade-up {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
