<template>
  <div class="today-plan">
    <!-- 无目标引导 -->
    <el-empty v-if="noGoal" description="还没有学习目标，先设定一个分数目标，我才能为你安排每日任务">
      <el-button type="primary" @click="router.push('/student/goal')">去设定目标</el-button>
    </el-empty>

    <template v-else-if="plan">
      <el-card class="plan-header-card">
        <div class="plan-header">
          <div class="plan-header-left">
            <div class="plan-date">{{ planDateText }}</div>
            <div class="plan-progress-line">
              <el-progress
                :percentage="completionPercent"
                :color="progressColor"
                :stroke-width="14"
                :format="() => `${completionPercent}%`"
              />
            </div>
            <div class="plan-meta">
              <el-tag :type="planTagType" size="small">{{ planStatusText }}</el-tag>
              <span class="plan-time">计划 {{ plan.plannedMinutes ?? 0 }} 分钟 / 已投入 {{ plan.actualMinutes ?? 0 }} 分钟</span>
            </div>
          </div>
          <div class="plan-header-right">
            <el-button plain @click="handleRefresh">刷新</el-button>
          </div>
        </div>
      </el-card>

      <!-- 任务项列表 -->
      <el-card class="plan-items-card">
        <template #header>
          <span class="card-title">📋 今日任务</span>
        </template>

        <div v-if="plan.items.length === 0" class="empty-items">
          <el-empty description="今天没有安排任务" :image-size="80" />
        </div>

        <div v-else class="plan-items">
          <div v-for="item in plan.items" :key="item.id" class="plan-item" :class="{ done: item.status === 'DONE', skipped: item.status === 'SKIPPED' }">
            <div class="item-left">
              <div class="item-icon" :class="item.taskType.toLowerCase()">{{ typeIcon(item.taskType) }}</div>
              <div class="item-info">
                <div class="item-title-row">
                  <span class="item-title">{{ item.title }}</span>
                  <el-tag :type="typeTagType(item.taskType)" size="small" effect="plain">{{ typeText(item.taskType) }}</el-tag>
                </div>
                <div v-if="item.description" class="item-desc">{{ item.description }}</div>
                <div class="item-meta">
                  <span v-if="item.targetCount">目标 {{ item.targetCount }} 题</span>
                  <span>约 {{ item.targetMinutes }} 分钟</span>
                  <span v-if="item.difficulty">难度 {{ item.difficulty }}</span>
                  <span v-if="item.status === 'DONE' && item.actualCorrect != null" class="actual-text">
                    实做 {{ item.actualCount }} 题 / 答对 {{ item.actualCorrect }} 题
                  </span>
                </div>
              </div>
            </div>
            <div class="item-right">
              <template v-if="item.status === 'DONE'">
                <el-tag type="success">已完成 ✓</el-tag>
              </template>
              <template v-else-if="item.status === 'SKIPPED'">
                <el-tag type="info">已跳过</el-tag>
              </template>
              <template v-else>
                <el-button type="primary" size="small" @click="startItem(item)">开始</el-button>
                <el-button size="small" @click="markItem(item, 'SKIPPED')">跳过</el-button>
              </template>
            </div>
          </div>
        </div>
      </el-card>
    </template>

    <el-skeleton v-else :rows="5" animated />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getTodayPlanApi, updatePlanItemStatusApi } from '../../../api/plan'

const router = useRouter()
const plan = ref(null)
const noGoal = ref(false)
const loading = ref(false)

const typeIcon = (type) => ({ REVIEW: '🔄', EXERCISE: '📝', NEW_LEARN: '📖', QA: '🤖', DOCUMENT: '📄' }[type] || '📌')
const typeText = (type) => ({ REVIEW: '复习', EXERCISE: '练习', NEW_LEARN: '新学', QA: '问答', DOCUMENT: '文档' }[type] || type)
const typeTagType = (type) => ({ REVIEW: 'warning', EXERCISE: 'primary', NEW_LEARN: 'success', QA: 'info', DOCUMENT: 'info' }[type] || 'info')

const completionPercent = computed(() => {
  if (!plan.value?.items?.length) return 0
  const done = plan.value.items.filter(i => i.status === 'DONE').length
  return Math.round((done / plan.value.items.length) * 100)
})
const planDateText = computed(() => {
  if (!plan.value?.planDate) return ''
  const d = new Date(plan.value.planDate + 'T00:00:00')
  const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
  return `${plan.value.planDate} 周${week}`
})
const planStatusText = computed(() => ({ PENDING: '待开始', IN_PROGRESS: '进行中', COMPLETED: '已完成' }[plan.value?.status] || plan.value?.status || ''))
const planTagType = computed(() => ({ PENDING: 'info', IN_PROGRESS: 'primary', COMPLETED: 'success' }[plan.value?.status] || 'info'))
const progressColor = computed(() => {
  const p = completionPercent.value
  return p >= 80 ? '#67c23a' : p >= 40 ? '#e6a23c' : '#f56c6c'
})

const loadPlan = async () => {
  loading.value = true
  try {
    const res = await getTodayPlanApi()
    plan.value = res.data || null
    noGoal.value = false
  } catch (error) {
    // 后端无目标时返回 code=400，前端据此展示引导
    if (error?.code === 400 || /目标/.test(error?.message || '')) {
      noGoal.value = true
      plan.value = null
    } else {
      ElMessage.error(error.message || '加载今日计划失败')
    }
  } finally {
    loading.value = false
  }
}

const handleRefresh = async () => {
  await loadPlan()
  ElMessage.success('已刷新')
}

const startItem = (item) => {
  // 复习到期错题 → 错题本重做；练习/新学 → 练习中心，带上知识点与 planItemId
  if (item.taskType === 'REVIEW') {
    const query = {
      planItemId: item.id,
      mastered: 0
    }
    if (item.subjectId) {
      query.subjectId = item.subjectId
    }
    router.push({ path: '/student/wrong', query })
    return
  }
  // 复习/练习/新学 → 跳转练习中心，带上知识点与 planItemId
  const query = {
    topic: item.knowledgePointId ? '' : item.title,
    subjectId: item.subjectId,
    planItemId: item.id
  }
  if (item.knowledgePointId) {
    query.knowledgePointId = item.knowledgePointId
  }
  if (item.difficulty) {
    query.difficulty = item.difficulty
  }
  if (item.targetCount) {
    query.questionCount = item.targetCount
  }
  router.push({ path: '/student/exercise', query })
}

const markItem = async (item, status) => {
  try {
    const res = await updatePlanItemStatusApi(item.id, status)
    plan.value = res.data || plan.value
    ElMessage.success(status === 'DONE' ? '已完成 ✓' : '已跳过')
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

onMounted(loadPlan)
</script>

<style scoped>
.today-plan { max-width: 860px; margin: 0 auto; padding: 8px 0 24px; }
.plan-header-card { margin-bottom: 16px; }
.plan-header { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.plan-header-left { flex: 1; }
.plan-date { font-size: 18px; font-weight: 600; margin-bottom: 10px; }
.plan-progress-line { margin-bottom: 10px; }
.plan-meta { display: flex; align-items: center; gap: 12px; font-size: 13px; color: #909399; }
.plan-time { color: #606266; }
.card-title { font-weight: 600; }

.plan-items { display: flex; flex-direction: column; gap: 10px; }
.plan-item {
  display: flex; align-items: center; justify-content: space-between;
  border: 1px solid #e4e7ed; border-radius: 10px; padding: 14px 16px;
  transition: all 0.2s;
}
.plan-item:hover { border-color: #c6e2ff; background: #fafcff; }
.plan-item.done { background: #f0f9eb; border-color: #c2e7b0; }
.plan-item.skipped { opacity: 0.6; }
.item-left { display: flex; gap: 12px; align-items: flex-start; }
.item-icon {
  width: 36px; height: 36px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  font-size: 18px; background: #ecf5ff; flex-shrink: 0;
}
.item-icon.review { background: #fdf6ec; }
.item-icon.exercise { background: #ecf5ff; }
.item-icon.new_learn { background: #f0f9eb; }
.item-title-row { display: flex; align-items: center; gap: 8px; }
.item-title { font-weight: 600; font-size: 15px; }
.item-desc { font-size: 13px; color: #606266; margin-top: 2px; }
.item-meta { display: flex; gap: 12px; font-size: 12px; color: #909399; margin-top: 6px; flex-wrap: wrap; }
.actual-text { color: #67c23a; }
.item-right { display: flex; gap: 8px; flex-shrink: 0; }
.empty-items { padding: 12px 0; }
</style>
