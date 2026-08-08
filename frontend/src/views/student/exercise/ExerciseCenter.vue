<template>
  <div class="exercise-page">
    <el-card class="config-card">
      <template #header>
        <div class="header-row">
          <span>练习中心</span>
          <div class="header-actions">
            <el-button :loading="recommending" @click="recommendConfig">智能推荐</el-button>
            <el-button type="primary" :loading="generating" @click="generateExercise">生成题目</el-button>
          </div>
        </div>
      </template>

      <el-form label-width="92px" class="config-form">
        <div class="config-hint-card">
          <div class="config-hint-text">
            <div class="config-hint-title">当前学习上下文</div>
            <div class="config-hint-desc">支持从问答、错题本或总结页带着学科与主题直接开始练习。</div>
          </div>
          <div class="config-hint-tags">
            <el-tag v-if="prefillSourceLabel" type="primary" effect="light">来自{{ prefillSourceLabel }}</el-tag>
            <el-tag v-if="routeTopic" type="success" effect="light">主题：{{ routeTopic }}</el-tag>
            <el-tag v-if="routeQueryText" type="info" effect="light">问题：{{ routeQueryPreview }}</el-tag>
          </div>
        </div>

        <el-form-item label="学科">
          <el-select v-model="form.subjectId" placeholder="请选择学科" class="full-width">
            <el-option v-for="item in subjects" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点">
          <el-select v-model="selectedKnowledgePointId" placeholder="可选：从知识点库选择" class="full-width" clearable>
            <el-option v-for="item in knowledgePoints" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点描述">
          <el-input v-model="form.topic" placeholder="例如：二叉树遍历、极限求解" />
        </el-form-item>
        <el-form-item label="题型">
          <el-select v-model="form.questionTypes" placeholder="请选择题型" class="full-width" multiple collapse-tags collapse-tags-tooltip>
            <el-option v-for="item in questionTypes" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="form.difficulty" placeholder="请选择难度" class="full-width">
            <el-option v-for="item in difficulties" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="题目数量">
          <el-input-number v-model="form.questionCount" :min="1" :max="20" class="full-width" />
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="question-card" v-loading="generating || submitting">
      <template #header>
        <div class="header-row wrap-row">
          <div>
            <div class="card-title">当前练习</div>
            <div class="card-subtitle">按题号逐题作答，提交后直接查看每题结果</div>
          </div>
          <div class="header-actions">
            <span v-if="paper && !submitted" class="timer-display">计时：{{ timerDisplay }}</span>
            <el-button plain :disabled="generating" @click="generateExercise">重新生成</el-button>
            <el-button type="primary" :loading="submitting" :disabled="!paper || submitted" @click="submitAnswers">提交整份练习</el-button>
          </div>
        </div>
      </template>

      <el-empty v-if="!paper" description="请选择参数后生成练习题" />

      <template v-else>
        <div class="meta-row">
          <el-tag>{{ paper.subjectName }}</el-tag>
          <el-tag type="success">{{ paper.questionType }}</el-tag>
          <el-tag v-if="paper.questionTypes && paper.questionTypes.length > 1" type="primary">{{ paper.questionTypes.join(' / ') }}</el-tag>
          <el-tag type="warning">{{ paper.difficulty }}</el-tag>
          <el-tag type="info">{{ paper.topic }}</el-tag>
          <el-tag type="primary">共 {{ paper.questionCount }} 题</el-tag>
        </div>

        <div class="question-nav" v-if="paper && paper.questions && paper.questions.length > 0">
          <div class="nav-title">题目导航</div>
          <div class="nav-grid">
            <button
              v-for="(q, idx) in paper.questions"
              :key="q.index"
              class="nav-btn"
              :class="{
                'nav-answered': answerMap[q.index] !== undefined && answerMap[q.index] !== '',
                'nav-current': currentQuestionIndex === idx
              }"
              @click="scrollToQuestion(idx)"
            >
              {{ idx + 1 }}
            </button>
          </div>
        </div>

        <div class="question-list">
          <el-card
            v-for="(question, idx) in paper.questions"
            :key="question.index"
            :id="`question-${idx}`"
            shadow="never"
            class="question-item"
          >
            <template #header>
              <div class="header-row wrap-row">
                <div class="question-title">第 {{ question.index }} 题 · {{ question.type }}</div>
                <el-tag v-if="questionResultMap[question.index]" :type="resolveResultTagType(questionResultMap[question.index])">
                  {{ resolveResultLabel(questionResultMap[question.index]) }}
                </el-tag>
              </div>
            </template>

            <div class="stem-content">{{ question.stem }}</div>

            <div v-if="question.type === '选择题'" class="answer-block">
              <el-radio-group v-model="answerMap[question.index]" :disabled="submitted" class="option-group">
                <div v-for="option in question.options || []" :key="option.label" class="option-item">
                  <el-radio :value="option.label">{{ option.label }}. {{ option.content }}</el-radio>
                </div>
              </el-radio-group>
            </div>

            <div v-else-if="question.type === '判断题'" class="answer-block">
              <el-radio-group v-model="answerMap[question.index]" :disabled="submitted">
                <el-radio value="正确">正确</el-radio>
                <el-radio value="错误">错误</el-radio>
              </el-radio-group>
            </div>

            <div v-else-if="question.type === '填空题'" class="answer-block">
              <el-input
                v-model="answerMap[question.index]"
                :disabled="submitted"
                placeholder="请输入答案"
                clearable
              />
            </div>

            <div v-else class="answer-block">
              <el-input
                v-model="answerMap[question.index]"
                type="textarea"
                :rows="5"
                resize="none"
                :disabled="submitted"
                placeholder="请输入你的答案"
              />
            </div>

            <div v-if="questionResultMap[question.index]" class="result-panel">
              <el-descriptions :column="1" border>
                <el-descriptions-item label="我的答案">{{ questionResultMap[question.index].userAnswer || '-' }}</el-descriptions-item>
                <el-descriptions-item v-if="question.type !== '简答题'" label="正确答案">
                  {{ questionResultMap[question.index].correctAnswer || '-' }}
                </el-descriptions-item>
                <el-descriptions-item v-else label="参考答案">
                  {{ questionResultMap[question.index].referenceAnswer || '-' }}
                </el-descriptions-item>
                <el-descriptions-item v-if="question.type === '简答题'" label="评分">
                  {{ questionResultMap[question.index].score ?? 0 }} 分
                </el-descriptions-item>
                <el-descriptions-item v-if="question.type === '简答题'" label="AI评价">
                  {{ questionResultMap[question.index].comment || '-' }}
                </el-descriptions-item>
                <el-descriptions-item :label="question.type === '简答题' ? 'AI详细评价' : '解析'">
                  {{ questionResultMap[question.index].analysis || '-' }}
                </el-descriptions-item>
              </el-descriptions>
            </div>
          </el-card>
        </div>

        <div v-if="submitResult" class="summary-bar">
          <el-alert
            :title="`本次共 ${submitResult.totalCount} 题，答对 ${submitResult.correctCount} 题`"
            type="success"
            :closable="false"
            show-icon
          />
          <div class="exercise-next-actions">
            <div class="exercise-next-header">
              <div>
                <div class="exercise-next-title">下一步怎么学</div>
                <div class="exercise-next-desc">根据这次练习结果，继续去复盘错题、沉淀总结，或回到 AI 追问。</div>
              </div>
              <el-tag type="warning" effect="light">正确率 {{ submitAccuracyText }}</el-tag>
            </div>
            <div class="exercise-next-buttons">
              <el-button type="primary" plain @click="goToWrongBookFromExercise">查看错题本</el-button>
              <el-button plain @click="goToSummaryFromExercise">去学习总结</el-button>
              <el-button plain @click="goToQaFromExercise">回到 AI 复盘</el-button>
            </div>
          </div>
        </div>
      </template>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listEnabledSubjectsApi } from '../../../api/subject'
import { listKnowledgePointsApi } from '../../../api/knowledge-point'
import { generateExerciseApi, recommendExerciseApi, submitExerciseApi } from '../../../api/exercise'
import { startStudySessionApi, endStudySessionApi } from '../../../api/studyrecord'

const route = useRoute()
const router = useRouter()
const subjects = ref([])
const knowledgePoints = ref([])
const selectedKnowledgePointId = ref(null)
/** 从今日任务点进练习时携带的计划明细项 id，提交时回传给后端驱动完成率回写 */
const planItemId = ref(null)
const generating = ref(false)
const submitting = ref(false)
const recommending = ref(false)
const paper = ref(null)
const submitResult = ref(null)
const EXERCISE_REVIEW_CONTEXT_KEY = 'qa.exerciseReviewContext'
const answerMap = ref({})
const currentQuestionIndex = ref(0)
const questionTypes = ['选择题', '填空题', '简答题', '判断题']
const difficulties = ['简单', '中等', '困难']
const form = reactive({
  subjectId: null,
  topic: '',
  questionTypes: ['简答题'],
  difficulty: '中等',
  questionCount: 5
})

const elapsedSeconds = ref(0)
let timerInterval = null
const studySessionId = ref(null)
const routeTopic = computed(() => typeof route.query.topic === 'string' ? route.query.topic.trim() : '')
const routeQueryText = computed(() => typeof route.query.query === 'string' ? route.query.query.trim() : '')
const routeQueryPreview = computed(() => routeQueryText.value.length > 28 ? `${routeQueryText.value.slice(0, 28)}...` : routeQueryText.value)
const prefillSource = computed(() => typeof route.query.source === 'string' ? route.query.source : '')
const prefillSourceLabel = computed(() => {
  const map = {
    qa: '问答',
    wrong: '错题本',
    summary: '学习总结'
  }
  return map[prefillSource.value] || ''
})
const activeSubjectId = computed(() => paper.value?.subjectId || form.subjectId || null)
const activeTopic = computed(() => paper.value?.topic || form.topic.trim() || routeTopic.value || '')
const submitAccuracyText = computed(() => {
  if (!submitResult.value?.totalCount) return '-'
  return `${Math.round((submitResult.value.correctCount / submitResult.value.totalCount) * 100)}%`
})

function startTimer() {
  elapsedSeconds.value = 0
  if (timerInterval) clearInterval(timerInterval)
  timerInterval = setInterval(() => { elapsedSeconds.value++ }, 1000)
}

const timerDisplay = computed(() => {
  const m = Math.floor(elapsedSeconds.value / 60).toString().padStart(2, '0')
  const s = (elapsedSeconds.value % 60).toString().padStart(2, '0')
  return `${m}:${s}`
})

onBeforeUnmount(async () => {
  if (timerInterval) clearInterval(timerInterval)
  if (studySessionId.value) {
    try {
      await endStudySessionApi({ sessionId: studySessionId.value })
    } catch {
      // ignore
    }
  }
})

const submitted = computed(() => !!submitResult.value)
const questionResultMap = computed(() => {
  const result = {}
  ;(submitResult.value?.questionResults || []).forEach((item) => {
    result[item.questionIndex] = item
  })
  return result
})

const applyRoutePrefill = () => {
  const routeSubjectId = Number(route.query.subjectId)
  if (Number.isFinite(routeSubjectId) && routeSubjectId > 0) {
    form.subjectId = routeSubjectId
  }
  if (routeTopic.value) {
    form.topic = routeTopic.value
  } else if (routeQueryText.value && !form.topic.trim()) {
    form.topic = routeQueryText.value
  }
  // 从班级练习跳转过来的预填参数
  if (route.query.questionType && typeof route.query.questionType === 'string') {
    const qt = route.query.questionType
    form.questionTypes = [qt]
  }
  if (route.query.difficulty && typeof route.query.difficulty === 'string') {
    form.difficulty = route.query.difficulty
  }
  if (route.query.questionCount) {
    const count = Number(route.query.questionCount)
    if (Number.isFinite(count) && count > 0) {
      form.questionCount = Math.min(count, 20)
    }
  }
  // 从今日任务跳转：记录 planItemId，提交时回传驱动计划完成率
  if (route.query.planItemId) {
    const pid = Number(route.query.planItemId)
    if (Number.isFinite(pid) && pid > 0) {
      planItemId.value = pid
    }
  }
}

const loadKnowledgePoints = async () => {
  if (!form.subjectId) {
    knowledgePoints.value = []
    selectedKnowledgePointId.value = null
    return
  }
  try {
    const res = await listKnowledgePointsApi(form.subjectId)
    knowledgePoints.value = res.data || []
    prefillKnowledgePoint()
  } catch {
    knowledgePoints.value = []
  }
}

/** 从今日任务跳转：按 query.knowledgePointId 预选知识点，自动填 topic */
const prefillKnowledgePoint = () => {
  const kpId = Number(route.query.knowledgePointId)
  if (!Number.isFinite(kpId) || kpId <= 0) return
  const point = knowledgePoints.value.find(p => p.id === kpId)
  if (point) {
    selectedKnowledgePointId.value = kpId
    form.topic = point.name
  }
}

const loadSubjects = async () => {
  const res = await listEnabledSubjectsApi()
  subjects.value = res.data || []
  applyRoutePrefill()
  if (!form.subjectId && subjects.value.length > 0) {
    form.subjectId = subjects.value[0].id
  }
  await loadKnowledgePoints()
}

watch(() => form.subjectId, async () => {
  selectedKnowledgePointId.value = null
  await loadKnowledgePoints()
})

watch(selectedKnowledgePointId, (value) => {
  if (!value) return
  const point = knowledgePoints.value.find(item => item.id === value)
  if (point) {
    form.topic = point.name
  }
})

const validateGenerateForm = () => {
  if (!form.subjectId) {
    ElMessage.warning('请选择学科')
    return false
  }
  if (!form.topic.trim()) {
    ElMessage.warning('请输入知识点')
    return false
  }
  if (!form.questionTypes || form.questionTypes.length === 0) {
    ElMessage.warning('请至少选择一种题型')
    return false
  }
  if (!form.difficulty) {
    ElMessage.warning('请选择难度')
    return false
  }
  if (!form.questionCount || form.questionCount < 1 || form.questionCount > 20) {
    ElMessage.warning('题目数量需在1到20之间')
    return false
  }
  return true
}

const buildInitialAnswers = (questions = []) => {
  const initial = {}
  questions.forEach((question) => {
    initial[question.index] = ''
  })
  return initial
}

function scrollToQuestion(idx) {
  currentQuestionIndex.value = idx
  const el = document.getElementById(`question-${idx}`)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

const recommendConfig = async () => {
  if (!form.subjectId) {
    ElMessage.warning('请先选择学科')
    return
  }
  recommending.value = true
  try {
    const res = await recommendExerciseApi(form.subjectId)
    const data = res.data || {}
    if (Array.isArray(data.recommendedQuestionTypes) && data.recommendedQuestionTypes.length > 0) {
      form.questionTypes = data.recommendedQuestionTypes
    }
    if (data.recommendedDifficulty) {
      form.difficulty = data.recommendedDifficulty
    }
    if (data.reason) {
      ElMessage.success(data.reason)
    }
  } catch {
    ElMessage.error('获取推荐失败')
  } finally {
    recommending.value = false
  }
}

const generateExercise = async () => {
  if (!validateGenerateForm() || generating.value) {
    return
  }
  generating.value = true
  try {
    const normalizedQuestionType = form.questionTypes.length > 1 ? '混合题型' : form.questionTypes[0]
    const selectedPoint = knowledgePoints.value.find(item => item.id === selectedKnowledgePointId.value)
    const topicText = form.topic.trim() || selectedPoint?.name || ''
    const res = await generateExerciseApi({
      subjectId: form.subjectId,
      topic: topicText,
      questionType: normalizedQuestionType,
      questionTypes: form.questionTypes,
      difficulty: form.difficulty,
      questionCount: form.questionCount
    })
    paper.value = res.data
    submitResult.value = null
    answerMap.value = buildInitialAnswers(paper.value?.questions)
    currentQuestionIndex.value = 0
    startTimer()
    ElMessage.success('题目生成成功')
  } catch (error) {
    ElMessage.error(error.message || '生成题目失败')
  } finally {
    generating.value = false
  }
}

const validateAnswers = () => {
  if (!paper.value) {
    ElMessage.warning('请先生成题目')
    return false
  }
  const incompleteQuestion = paper.value.questions.find((question) => !String(answerMap.value[question.index] || '').trim())
  if (incompleteQuestion) {
    ElMessage.warning(`请完成第 ${incompleteQuestion.index} 题作答`)
    return false
  }
  return true
}

const goToWrongBookFromExercise = () => {
  const query = {}
  if (activeSubjectId.value) {
    query.subjectId = String(activeSubjectId.value)
  }
  if (activeTopic.value) {
    query.topic = activeTopic.value
  }
  query.source = 'exercise'
  router.push({ path: '/student/wrong', query })
}

const goToSummaryFromExercise = () => {
  const query = {}
  if (activeSubjectId.value) {
    query.subjectId = String(activeSubjectId.value)
  }
  if (activeTopic.value) {
    query.topic = activeTopic.value
  }
  query.source = 'exercise'
  router.push({ path: '/student/summary', query })
}

const goToQaFromExercise = () => {
  const query = {
    source: 'exercise'
  }
  if (activeSubjectId.value) {
    query.subjectId = String(activeSubjectId.value)
  }
  if (activeTopic.value) {
    query.topic = activeTopic.value
    query.query = `我刚做完一组关于“${activeTopic.value}”的练习，请帮我基于本次答题结果复盘易错点并给出下一步建议。`
  }
  const exerciseReviewContext = submitResult.value
    ? {
        source: 'exercise',
        subjectId: activeSubjectId.value || null,
        topic: activeTopic.value || '',
        difficulty: paper.value?.difficulty || form.difficulty || '',
        questionType: paper.value?.questionType || (form.questionTypes.length > 1 ? '混合题型' : (form.questionTypes[0] || '')),
        questionCount: paper.value?.questionCount || form.questionCount || submitResult.value.totalCount || 0,
        totalCount: submitResult.value.totalCount || 0,
        correctCount: submitResult.value.correctCount || 0,
        exerciseIds: submitResult.value.exerciseIds || [],
        questionResults: (submitResult.value.questionResults || []).map(item => ({
          exerciseId: item.exerciseId,
          questionIndex: item.questionIndex,
          type: item.type,
          stem: item.stem,
          userAnswer: item.userAnswer,
          correct: item.correct,
          score: item.score,
          correctAnswer: item.correctAnswer,
          referenceAnswer: item.referenceAnswer,
          analysis: item.analysis,
          comment: item.comment
        }))
      }
    : null
  if (exerciseReviewContext) {
    sessionStorage.setItem(EXERCISE_REVIEW_CONTEXT_KEY, JSON.stringify(exerciseReviewContext))
  } else {
    sessionStorage.removeItem(EXERCISE_REVIEW_CONTEXT_KEY)
  }
  router.push({ path: '/student/qa', query })
}

const submitAnswers = async () => {
  if (!validateAnswers() || submitting.value || submitted.value) {
    return
  }
  submitting.value = true
  try {
    const totalQuestions = paper.value.questions.length || 1
    const res = await submitExerciseApi({
      subjectId: paper.value.subjectId,
      topic: paper.value.topic,
      questionType: paper.value.questionType,
      difficulty: paper.value.difficulty,
      questionCount: paper.value.questionCount,
      durationSeconds: elapsedSeconds.value,
      planItemId: planItemId.value,
      answers: paper.value.questions.map((question) => ({
        questionIndex: question.index,
        questionId: question.questionId || null,
        type: question.type,
        stem: question.stem,
        options: question.options || [],
        correctAnswer: question.correctAnswer,
        analysis: question.analysis,
        referenceAnswer: question.referenceAnswer,
        userAnswer: String(answerMap.value[question.index] || '').trim(),
        elapsedSeconds: Math.round(elapsedSeconds.value / totalQuestions)
      }))
    })
    submitResult.value = res.data
    ElMessage.success('提交成功')
  } catch (error) {
    ElMessage.error(error.message || '提交答案失败')
  } finally {
    submitting.value = false
  }
}

const resolveResultTagType = (result) => {
  if (result.type === '简答题') {
    return result.correct ? 'success' : 'warning'
  }
  return result.correct ? 'success' : 'danger'
}

const resolveResultLabel = (result) => {
  if (result.type === '简答题') {
    return result.correct ? '已评分-达标' : '已评分'
  }
  return result.correct ? '正确' : '错误'
}

onMounted(async () => {
  applyRoutePrefill()

  try {
    const sessionRes = await startStudySessionApi({
      bizType: 'EXERCISE_PRACTICE',
      actionDesc: '练习学习'
    })
    studySessionId.value = sessionRes?.data?.sessionId || null
  } catch {
    // ignore
  }

  try {
    await loadSubjects()
  } catch (error) {
    ElMessage.error(error.message || '页面初始化失败')
  }
})
</script>

<style scoped>
.exercise-page {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: 16px;
}

.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.wrap-row {
  flex-wrap: wrap;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.timer-display {
  font-size: 14px;
  font-weight: 600;
  color: #409eff;
  font-variant-numeric: tabular-nums;
}

.config-card,
.question-card {
  min-height: calc(100vh - 120px);
}

.config-form,
.question-list,
.summary-bar {
  margin-top: 16px;
}

.config-hint-card {
  margin-bottom: 16px;
  padding: 14px 16px;
  border-radius: 14px;
  border: 1px solid #dbeafe;
  background: linear-gradient(135deg, #f8fbff, #eff6ff);
}

.config-hint-text {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.config-hint-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.config-hint-desc {
  font-size: 12px;
  color: #606266;
}

.config-hint-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.full-width {
  width: 100%;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
}

.card-subtitle {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.question-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.question-item {
  border-radius: 12px;
}

.question-title {
  font-size: 15px;
  font-weight: 600;
}

.stem-content {
  white-space: pre-wrap;
  line-height: 1.8;
  color: #303133;
}

.answer-block {
  margin-top: 16px;
}

.option-group {
  display: flex !important;
  flex-direction: column;
  gap: 0;
}

.option-item {
  margin-bottom: 10px;
}

.result-panel {
  margin-top: 16px;
}

.summary-bar {
  margin-bottom: 8px;
}

.exercise-next-actions {
  margin-top: 14px;
  padding: 14px 16px;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  background: #fafcff;
}

.exercise-next-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.exercise-next-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.exercise-next-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #606266;
}

.exercise-next-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.question-nav {
  position: sticky;
  top: 16px;
  padding: 12px;
  border: 1px solid #e4e7ed;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  margin-bottom: 16px;
}

.nav-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
}

.nav-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.nav-btn {
  width: 36px;
  height: 36px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  background: #f5f7fa;
  color: #606266;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
}

.nav-btn:hover {
  border-color: #409eff;
  color: #409eff;
  background: #ecf5ff;
}

.nav-answered {
  background: #e6f7f0;
  border-color: #67c23a;
  color: #67c23a;
}

.nav-answered:hover {
  background: #d4edda;
  border-color: #529b2e;
  color: #529b2e;
}

.nav-current {
  border-color: #409eff;
  color: #fff;
  background: #409eff;
  box-shadow: 0 2px 6px rgba(64, 158, 255, 0.35);
}

.nav-current:hover {
  background: #337ecc;
  border-color: #337ecc;
  color: #fff;
}

@media (max-width: 960px) {
  .exercise-page {
    grid-template-columns: 1fr;
  }
}
</style>
