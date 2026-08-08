<template>
  <div class="goal-center">
    <el-card class="goal-card">
      <template #header>
        <div class="card-header">
          <span class="card-header-title">🎯 学习目标</span>
          <el-button v-if="goal && !editing" type="primary" plain size="small" @click="enterEdit">
            编辑目标
          </el-button>
        </div>
      </template>

      <!-- 已有目标：展示模式 -->
      <div v-if="goal && !editing" class="goal-display">
        <div class="score-goal-block">
          <div class="score-goal-header">
            <div>
              <div class="goal-title">{{ goal.title || '未命名目标' }}</div>
              <div class="goal-subject">{{ subjectName(goal.subjectId) }}</div>
            </div>
            <div class="goal-deadline" v-if="goal.targetDate">
              <div class="deadline-label">截止</div>
              <div class="deadline-date">{{ goal.targetDate }}</div>
              <div class="deadline-remaining" v-if="goal.remainingDays != null">
                还剩 <strong>{{ goal.remainingDays }}</strong> 天
              </div>
            </div>
          </div>

          <div class="score-progress-row">
            <div class="score-numbers">
              <span class="score-current">{{ estimatedText }}</span>
              <span class="score-sep">/</span>
              <span class="score-target">{{ goal.targetScore ?? '-' }} 分</span>
            </div>
            <div class="score-bar">
              <el-progress
                :percentage="scorePercent"
                :color="scoreColor"
                :stroke-width="16"
                :format="() => `${scorePercent}%`"
              />
            </div>
          </div>

          <div class="score-gap" v-if="goal.gap != null">
            <span v-if="goal.gap > 0" class="gap-negative">距目标还差 {{ goal.gap.toFixed(1) }} 分</span>
            <span v-else class="gap-positive">已达成目标，可以冲击更高分数！</span>
          </div>

          <div class="goal-meta-row">
            <span v-if="goal.dailyMinutes" class="meta-chip">📅 每日 {{ goal.dailyMinutes }} 分钟</span>
            <span v-if="goal.startDate" class="meta-chip">▶ 始于 {{ goal.startDate }}</span>
            <el-tag :type="goal.status === 'ACTIVE' ? 'success' : 'info'" size="small">{{ goal.status }}</el-tag>
          </div>
        </div>

        <!-- 旧周目标兼容展示 -->
        <el-row :gutter="20" v-if="goal.weeklyExerciseTarget || goal.weeklyStudyMinutesTarget" class="legacy-goals">
          <el-col :span="12">
            <el-card shadow="never" class="metric-card exercise-metric">
              <div class="metric-label">每周练习目标</div>
              <div class="metric-value">{{ goal.weeklyExerciseTarget }} <span class="metric-unit">次</span></div>
              <div class="metric-detail">本周已完成 <strong>{{ goal.currentExerciseCount ?? 0 }}</strong> 次</div>
            </el-card>
          </el-col>
          <el-col :span="12">
            <el-card shadow="never" class="metric-card study-metric">
              <div class="metric-label">每周学习时长</div>
              <div class="metric-value">{{ goal.weeklyStudyMinutesTarget }} <span class="metric-unit">分钟</span></div>
              <div class="metric-detail">本周已学习 <strong>{{ goal.currentStudyMinutes ?? 0 }}</strong> 分钟</div>
            </el-card>
          </el-col>
        </el-row>

        <div v-if="goal.note" class="goal-note-display">
          <div class="note-label">备注</div>
          <div class="note-text">{{ goal.note }}</div>
        </div>
      </div>

      <!-- 编辑/创建表单 -->
      <div v-else class="goal-edit">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="goal-form">
          <el-form-item label="目标科目" prop="subjectId">
            <el-select v-model="form.subjectId" placeholder="选择要提升的科目" style="width: 100%">
              <el-option v-for="s in subjects" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item>

          <el-form-item label="目标名称" prop="title">
            <el-input v-model="form.title" placeholder="例如：期末高数 85 分" maxlength="100" />
          </el-form-item>

          <el-form-item label="目标分数" prop="targetScore">
            <el-input-number v-model="form.targetScore" :min="1" :max="100" :step="1" controls-position="right" style="width: 100%" />
            <div class="form-tip">0 ~ 100 分，系统会根据你的掌握度实时估算当前能考多少分</div>
          </el-form-item>

          <el-form-item label="每日学习时长" prop="dailyMinutes">
            <el-input-number v-model="form.dailyMinutes" :min="10" :max="240" :step="5" controls-position="right" style="width: 100%" />
            <div class="form-tip">系统按此时长为你安排每日任务（分钟）</div>
          </el-form-item>

          <el-form-item label="开始日期" prop="startDate">
            <el-date-picker v-model="form.startDate" type="date" placeholder="选择开始日期" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>

          <el-form-item label="截止日期" prop="targetDate">
            <el-date-picker v-model="form.targetDate" type="date" placeholder="目标达成日 / 考试日" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>

          <el-form-item label="备注" prop="note">
            <el-input v-model="form.note" type="textarea" :rows="2" :maxlength="255" show-word-limit placeholder="给自己写一句鼓励的话吧" />
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="handleSubmit">
              {{ goal ? '保存修改' : '设定目标' }}
            </el-button>
            <el-button v-if="goal" @click="cancelEdit">取消</el-button>
          </el-form-item>
        </el-form>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getMyGoalApi, updateMyGoalApi } from '../../../api/goal'
import { listEnabledSubjectsApi } from '../../../api/subject'

const goal = ref(null)
const editing = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const subjects = ref([])

const form = reactive({
  subjectId: null,
  title: '',
  targetScore: 85,
  dailyMinutes: 60,
  startDate: '',
  targetDate: '',
  note: ''
})

const rules = {
  subjectId: [{ required: true, message: '请选择科目', trigger: 'change' }],
  title: [{ required: true, message: '请输入目标名称', trigger: 'blur' }],
  targetScore: [{ required: true, message: '请输入目标分数', trigger: 'blur' }]
}

const estimatedText = computed(() => {
  if (goal.value?.estimatedScore == null) return '—'
  return goal.value.estimatedScore
})
const scorePercent = computed(() => {
  if (goal.value?.estimatedScore == null) return 0
  const target = goal.value.targetScore || 100
  return Math.min(100, Math.round((goal.value.estimatedScore / target) * 100))
})
const scoreColor = computed(() => {
  if (goal.value?.gap == null) return '#909399'
  return goal.value.gap > 0 ? '#e6a23c' : '#67c23a'
})

const subjectName = (id) => {
  const s = subjects.value.find(item => item.id === id)
  return s ? s.name : (id ? `科目#${id}` : '')
}

const loadSubjects = async () => {
  try {
    const res = await listEnabledSubjectsApi()
    subjects.value = res.data || []
  } catch (e) {
    subjects.value = []
  }
}

const loadGoal = async () => {
  try {
    const res = await getMyGoalApi()
    goal.value = res.data || null
    if (goal.value && !goal.value.subjectId) {
      goal.value = null  // 空响应（无分数目标）
    }
  } catch (e) {
    if (e?.code !== 404) {
      ElMessage.error(e.message || '加载目标失败')
    }
  }
}

const fillForm = () => {
  if (goal.value) {
    form.subjectId = goal.value.subjectId ?? null
    form.title = goal.value.title ?? ''
    form.targetScore = goal.value.targetScore ?? 85
    form.dailyMinutes = goal.value.dailyMinutes ?? 60
    form.startDate = goal.value.startDate ?? ''
    form.targetDate = goal.value.targetDate ?? ''
    form.note = goal.value.note ?? ''
  } else {
    form.subjectId = subjects.value[0]?.id ?? null
    form.title = ''
    form.targetScore = 85
    form.dailyMinutes = 60
    form.startDate = ''
    form.targetDate = ''
    form.note = ''
  }
}

const enterEdit = () => {
  fillForm()
  editing.value = true
}

const cancelEdit = () => {
  editing.value = false
}

const handleSubmit = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const payload = {
      subjectId: form.subjectId,
      title: form.title.trim(),
      targetScore: form.targetScore,
      dailyMinutes: form.dailyMinutes,
      startDate: form.startDate || null,
      targetDate: form.targetDate || null,
      note: form.note || null
    }
    const res = await updateMyGoalApi(payload)
    goal.value = res.data
    editing.value = false
    ElMessage.success(goal.value?.id ? '目标已保存' : '目标已设定')
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await loadSubjects()
  await loadGoal()
})
</script>

<style scoped>
.goal-center {
  max-width: 860px;
  margin: 0 auto;
  animation: fade-up 0.4s ease;
}

@keyframes fade-up {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

.goal-card {
  border-radius: 16px;
  border: 1px solid rgba(99, 102, 241, 0.1);
  box-shadow: 0 2px 16px rgba(99, 102, 241, 0.06);
}

.goal-card :deep(.el-card__header) {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: #fff;
  padding: 18px 24px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-header-title {
  font-size: 17px;
  font-weight: 600;
}

/* 分数目标展示 */
.score-goal-block {
  background: linear-gradient(135deg, #f5f7ff 0%, #fdf2f8 100%);
  border: 1px solid #e0e7ff;
  border-radius: 12px;
  padding: 20px 24px;
}
.score-goal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}
.goal-title { font-size: 18px; font-weight: 700; }
.goal-subject { font-size: 13px; color: #8b5cf6; margin-top: 4px; }
.goal-deadline { text-align: right; }
.deadline-label { font-size: 12px; color: #909399; }
.deadline-date { font-size: 15px; font-weight: 600; }
.deadline-remaining { font-size: 12px; color: #f56c6c; margin-top: 2px; }

.score-progress-row { margin-bottom: 10px; }
.score-numbers {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 8px;
}
.score-current { font-size: 40px; font-weight: 800; color: #409eff; line-height: 1; }
.score-sep { font-size: 20px; color: #c0c4cc; }
.score-target { font-size: 20px; font-weight: 600; color: #606266; }
.score-bar :deep(.el-progress-bar__outer) { background: #e5e7eb; }

.score-gap { margin: 10px 0 12px; font-size: 14px; }
.gap-negative { color: #e6a23c; }
.gap-positive { color: #67c23a; }

.goal-meta-row { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }
.meta-chip {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  padding: 3px 10px;
  font-size: 12px;
  color: #606266;
}

/* 旧周目标 */
.legacy-goals { margin-top: 16px; }
.metric-card { border-radius: 10px; }
.metric-label { font-size: 13px; color: #909399; margin-bottom: 6px; }
.metric-value { font-size: 26px; font-weight: 700; }
.metric-unit { font-size: 13px; color: #909399; font-weight: 400; }
.metric-detail { font-size: 12px; color: #606266; margin-top: 6px; }

.goal-note-display { margin-top: 16px; padding: 12px 16px; background: #faf5ff; border-radius: 8px; }
.note-label { font-size: 12px; color: #8b5cf6; margin-bottom: 4px; }
.note-text { font-size: 14px; color: #4a4a4a; }

.form-tip { font-size: 12px; color: #c0c4cc; margin-top: 4px; }
</style>
