<template>
  <el-card v-loading="loading">
    <template #header>
      <div class="header-row">
        <div>
          <div class="title-text">练习历史</div>
          <div class="subtitle-text">按试卷批次查看历史练习记录，点击试卷标题展开查看每题详情</div>
        </div>
        <div style="display: flex; gap: 8px;">
          <el-button @click="exportExcel">导出 Excel</el-button>
          <el-button @click="loadData">刷新</el-button>
        </div>
      </div>
    </template>

    <div class="filter-bar">
      <el-select v-model="filterSubjectId" placeholder="筛选科目" clearable size="small" @change="loadData">
        <el-option v-for="s in subjects" :key="s.id" :label="s.name" :value="s.id" />
      </el-select>
      <el-date-picker
        v-model="filterDateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        size="small"
        value-format="YYYY-MM-DD"
        @change="loadData"
      />
      <el-button size="small" @click="resetFilters">重置</el-button>
    </div>

    <el-empty v-if="papers.length === 0 && !loading" description="暂无练习历史，先去练习中心提交一次答案吧" />

    <div v-else class="paper-list">
      <div v-for="paper in papers" :key="paper.paperId" class="paper-card">
        <!-- 试卷头部（可点击展开/收起） -->
        <div class="paper-header" @click="togglePaper(paper.paperId)">
          <div class="paper-info">
            <div class="paper-tags">
              <el-tag size="small">{{ paper.subjectName }}</el-tag>
              <el-tag size="small" type="success">{{ paper.questionType }}</el-tag>
              <el-tag size="small" type="warning">{{ paper.difficulty }}</el-tag>
              <span class="topic-text">{{ paper.topic }}</span>
            </div>
            <div class="paper-meta">
              共 {{ paper.questionCount }} 题 &nbsp;·&nbsp; 答对 {{ paper.correctCount }} 题 &nbsp;·&nbsp; {{ formatTime(paper.createTime) }}
            </div>
          </div>
          <div class="paper-right">
            <el-tag
              :type="scoreTagType(paper.correctCount, paper.questionCount)"
              size="large"
              class="score-tag"
            >
              {{ paper.correctCount }} / {{ paper.questionCount }}
            </el-tag>
            <span class="arrow-icon" :class="{ 'arrow-expanded': expandedMap[paper.paperId] }">▼</span>
          </div>
        </div>

        <!-- 题目列表（展开后显示） -->
        <div v-if="expandedMap[paper.paperId]" class="question-list">
          <div
            v-for="q in paper.questions"
            :key="q.id"
            class="question-item"
            :class="q.correct ? 'question-correct' : 'question-wrong'"
          >
            <div class="question-header">
              <span class="question-num">第 {{ q.questionIndex }} 题</span>
              <el-tag :type="q.correct ? 'success' : 'danger'" size="small">
                {{ q.correct ? '正确' : '错误' }}
              </el-tag>
            </div>

            <div class="question-stem">{{ q.questionStem }}</div>

            <!-- 选择题选项 -->
            <div v-if="q.options && q.options.length > 0" class="question-options">
              <div
                v-for="opt in q.options"
                :key="opt.label"
                class="option-line"
                :class="{
                  'option-is-correct': opt.label === q.correctAnswer,
                  'option-is-wrong': opt.label === q.userAnswer && opt.label !== q.correctAnswer
                }"
              >
                <span class="option-label">{{ opt.label }}.</span>
                <span class="option-content">{{ opt.content }}</span>
              </div>
            </div>

            <!-- 答案行 -->
            <div class="answer-row">
              <span class="answer-label">我的答案：</span>
              <span :class="q.correct ? 'text-success' : 'text-danger'">{{ q.userAnswer || '-' }}</span>
              <template v-if="!q.correct">
                <span class="answer-sep">|</span>
                <span class="answer-label">正确答案：</span>
                <span class="text-success">{{ q.correctAnswer || '-' }}</span>
              </template>
            </div>

            <!-- 简答题评分 -->
            <div v-if="q.score !== null && q.score !== undefined && paper.questionType === '简答题'" class="score-row">
              <span class="answer-label">评分：</span>{{ q.score }} 分
            </div>
            <div v-if="q.evaluationComment" class="comment-row">
              <span class="answer-label">AI评价：</span>{{ q.evaluationComment }}
            </div>

            <!-- 解析 -->
            <div v-if="q.analysis" class="analysis-row">
              <span class="answer-label">解析：</span>{{ q.analysis }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div class="pagination-wrap" v-if="pagination.total > pagination.size">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[5, 10, 20]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="loadData"
        @size-change="onSizeChange"
      />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listExercisePapersApi } from '../../../api/exercise'
import { listEnabledSubjectsApi } from '../../../api/subject'
import request from '../../../api/request'

const papers = ref([])
const loading = ref(false)
const expandedMap = ref({})
const pagination = ref({ page: 1, size: 10, total: 0 })
const filterSubjectId = ref(null)
const filterDateRange = ref(null)
const subjects = ref([])

const onSizeChange = (newSize) => {
  pagination.value.size = newSize
  pagination.value.page = 1
  loadData()
}

const formatTime = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

const scoreTagType = (correct, total) => {
  if (total === 0) return 'info'
  const rate = correct / total
  if (rate === 1) return 'success'
  if (rate >= 0.6) return 'warning'
  return 'danger'
}

const togglePaper = (paperId) => {
  expandedMap.value = { ...expandedMap.value, [paperId]: !expandedMap.value[paperId] }
}

const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.value.page,
      size: pagination.value.size,
    }
    if (filterSubjectId.value) {
      params.subjectId = filterSubjectId.value
    }
    if (filterDateRange.value && filterDateRange.value.length === 2) {
      params.startDate = filterDateRange.value[0]
      params.endDate = filterDateRange.value[1]
    }
    const res = await listExercisePapersApi(params)
    const pageData = res.data || {}
    papers.value = pageData.list || []
    pagination.value.total = pageData.total || 0
    // 默认展开第一份试卷
    if (papers.value.length > 0) {
      expandedMap.value = { [papers.value[0].paperId]: true }
    }
  } catch (error) {
    ElMessage.error(error.message || '加载练习历史失败')
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filterSubjectId.value = null
  filterDateRange.value = null
  loadData()
}

async function loadSubjects() {
  try {
    const res = await listEnabledSubjectsApi()
    subjects.value = res.data || []
  } catch (e) {
    // silent
  }
}

async function exportExcel() {
  try {
    const blob = await request.get('/exercises/export', { responseType: 'blob' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '练习记录.xlsx'
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error('导出失败')
  }
}

onMounted(() => {
  loadSubjects()
  loadData()
})
</script>

<style scoped>
.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.title-text {
  font-size: 16px;
  font-weight: 600;
}

.subtitle-text {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.paper-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.paper-card {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  overflow: hidden;
}

.paper-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  cursor: pointer;
  background: #fafafa;
  transition: background 0.2s;
  gap: 12px;
}

.paper-header:hover {
  background: #f0f2f5;
}

.paper-info {
  flex: 1;
  min-width: 0;
}

.paper-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.topic-text {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
}

.paper-meta {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.paper-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.score-tag {
  font-size: 14px;
  font-weight: 600;
}

.arrow-icon {
  display: inline-block;
  font-size: 14px;
  color: #909399;
  transition: transform 0.25s;
}

.arrow-expanded {
  transform: rotate(180deg);
}

/* 题目列表 */
.question-list {
  border-top: 1px solid #e4e7ed;
  padding: 0 16px 12px;
}

.question-item {
  padding: 14px 0 14px;
  border-bottom: 1px dashed #e4e7ed;
}

.question-item:last-child {
  border-bottom: none;
}

.question-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.question-num {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.question-stem {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
}

/* 选项 */
.question-options {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.option-line {
  display: flex;
  align-items: flex-start;
  gap: 4px;
  font-size: 13px;
  padding: 4px 8px;
  border-radius: 4px;
  line-height: 1.7;
}

.option-label {
  font-weight: 600;
  flex-shrink: 0;
  min-width: 20px;
}

.option-content {
  color: #606266;
}

.option-is-correct {
  background: #f0f9eb;
  color: #67c23a;
}

.option-is-correct .option-content {
  color: #67c23a;
  font-weight: 500;
}

.option-is-wrong {
  background: #fef0f0;
  color: #f56c6c;
}

.option-is-wrong .option-content {
  color: #f56c6c;
}

/* 答案行 */
.answer-row {
  margin-top: 10px;
  font-size: 13px;
  color: #606266;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.answer-label {
  color: #909399;
}

.answer-sep {
  color: #dcdfe6;
  margin: 0 4px;
}

.text-success {
  color: #67c23a;
  font-weight: 500;
}

.text-danger {
  color: #f56c6c;
  font-weight: 500;
}

.score-row,
.comment-row {
  margin-top: 6px;
  font-size: 13px;
  color: #606266;
}

.analysis-row {
  margin-top: 8px;
  font-size: 13px;
  color: #606266;
  line-height: 1.7;
  white-space: pre-wrap;
  background: #f5f7fa;
  padding: 8px 10px;
  border-radius: 4px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>
