<template>
  <div class="wb-root">
    <!-- 顶部工具栏 -->
    <div class="wb-toolbar">
      <div class="wb-toolbar-left">
        <div class="wb-title-wrap">
          <span class="wb-title">📕 错题本</span>
          <span class="wb-subtitle" v-if="activeTab === 'list'">共 {{ pagination.total }} 题</span>
        </div>

        <!-- 标签页切换 -->
        <el-tabs v-model="activeTab" class="wb-tabs" @tab-change="onTabChange">
          <el-tab-pane label="错题列表" name="list" />
          <el-tab-pane label="薄弱分析" name="analysis" />
          <el-tab-pane label="闪卡复习" name="flashcards" />
        </el-tabs>

        <!-- 筛选器（仅在列表页显示） -->
        <template v-if="activeTab === 'list'">
          <el-button
            :type="filterDueToday ? 'warning' : 'default'"
            size="small"
            @click="toggleDueToday"
            style="margin-right:8px"
          >🔔 今日待复习{{ filterDueToday ? ' ✓' : '' }}</el-button>
          <el-select v-model="filterSubjectId" class="filter-select">
            <el-option label="全部学科" :value="null" />
            <el-option
              v-for="s in subjects"
              :key="s.id"
              :label="subjectOptionLabel(s)"
              :value="s.id"
            />
          </el-select>

          <el-select v-model="filterQuestionType" class="filter-select">
            <el-option label="全部题型" :value="null" />
            <el-option v-for="t in questionTypes" :key="t" :label="typeOptionLabel(t)" :value="t" />
          </el-select>

          <el-select v-model="filterMastered" class="filter-select">
            <el-option label="全部状态" :value="null" />
            <el-option label="未掌握" :value="0" />
            <el-option label="已掌握" :value="1" />
          </el-select>
        </template>
      </div>

      <div class="wb-toolbar-right">
        <template v-if="activeTab === 'list'">
          <el-dropdown @command="handleExport">
            <el-button>导出</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="excel">导出 Excel</el-dropdown-item>
                <el-dropdown-item command="json">导出 JSON</el-dropdown-item>
                <el-dropdown-item command="md">导出 Markdown</el-dropdown-item>
                <el-dropdown-item command="txt">导出 TXT</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button @click="loadData" :loading="loading">刷新</el-button>
          <el-button
            type="primary"
            :disabled="selectedIds.length === 0"
            @click="openRedoDialog"
          >
            重做选中 ({{ selectedIds.length }})
          </el-button>
        </template>
        <template v-else>
          <el-button @click="loadWeakAnalysis" :loading="analysisLoading">刷新分析</el-button>
        </template>
      </div>
    </div>

    <!-- 薄弱分析面板 -->
    <div v-if="activeTab === 'analysis'" class="wb-analysis-wrap" v-loading="analysisLoading">
      <el-empty v-if="!analysisData && !analysisLoading" description="暂无分析数据，先去做题积累错题吧" />
      <div v-else-if="analysisData" class="analysis-content">
        <div class="analysis-grid">
          <!-- 学科分布 -->
          <div class="analysis-card">
            <div class="analysis-card-title">按学科分布</div>
            <el-empty v-if="!analysisData.subjectDistribution || analysisData.subjectDistribution.length === 0" description="暂无数据" :image-size="60" />
            <div v-else class="dist-list">
              <div v-for="item in analysisData.subjectDistribution" :key="item.subjectName" class="dist-item">
                <span class="dist-label">{{ item.subjectName }}</span>
                <el-progress
                  :percentage="Math.round((item.wrongCount / analysisData.subjectDistribution.reduce((s, x) => s + x.wrongCount, 0)) * 100)"
                  :stroke-width="12"
                  class="dist-bar"
                />
                <span class="dist-count">{{ item.wrongCount }} 题</span>
              </div>
            </div>
          </div>

          <!-- 题型分布 -->
          <div class="analysis-card">
            <div class="analysis-card-title">按题型分布</div>
            <el-empty v-if="!analysisData.typeDistribution || analysisData.typeDistribution.length === 0" description="暂无数据" :image-size="60" />
            <div v-else class="dist-list">
              <div v-for="item in analysisData.typeDistribution" :key="item.questionType" class="dist-item">
                <span class="dist-label">{{ item.questionType }}</span>
                <el-progress
                  :percentage="Math.round((item.wrongCount / analysisData.typeDistribution.reduce((s, x) => s + x.wrongCount, 0)) * 100)"
                  :stroke-width="12"
                  status="warning"
                  class="dist-bar"
                />
                <span class="dist-count">{{ item.wrongCount }} 题</span>
              </div>
            </div>
          </div>
        </div>

        <!-- AI 建议 -->
        <div class="analysis-ai-block">
          <div class="analysis-card-title">AI 学习建议</div>
          <div class="ai-advice-text">{{ analysisData.aiAdvice || '暂无建议' }}</div>
          <div class="analysis-next-actions">
            <div class="analysis-next-title">继续推进这轮复习</div>
            <div class="analysis-next-buttons">
              <el-button type="primary" plain @click="goToExerciseFromWrong()">继续练习当前主题</el-button>
              <el-button plain @click="goToQaFromWrong()">去 AI 提问</el-button>
              <el-button plain @click="goToSummaryFromWrong()">查看学习总结</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 闪卡复习 -->
    <div v-else-if="activeTab === 'flashcards'" class="flashcard-section">
      <div class="flashcard-controls">
        <el-select v-model="flashcardSubjectId" placeholder="选择学科" clearable size="small" @change="loadFlashcards">
          <el-option label="全部学科" :value="null" />
          <el-option v-for="s in subjects" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
        <el-button type="primary" size="small" :loading="flashcardLoading" @click="loadFlashcards">
          {{ flashcardLoading ? '生成中...' : '🔄 重新生成' }}
        </el-button>
      </div>

      <div v-if="flashcards.length === 0 && !flashcardLoading" class="flashcard-empty">
        <el-empty description="点击上方按钮生成闪卡" />
      </div>

      <div v-else class="flashcard-container">
        <div class="flashcard-card" :class="{ flipped: flashcardFlipped }" @click="flashcardFlipped = !flashcardFlipped">
          <div class="flashcard-front">
            <div class="flashcard-label">题目</div>
            <div class="flashcard-text">{{ flashcards[flashcardIndex]?.front }}</div>
            <div class="flashcard-hint">点击翻转查看答案</div>
          </div>
          <div class="flashcard-back">
            <div class="flashcard-label">答案</div>
            <div class="flashcard-text">{{ flashcards[flashcardIndex]?.back }}</div>
            <div class="flashcard-hint">点击翻转回题目</div>
          </div>
        </div>

        <div class="flashcard-nav">
          <el-button :disabled="flashcardIndex <= 0" @click="flashcardIndex--; flashcardFlipped = false">上一张</el-button>
          <span class="flashcard-count">{{ flashcardIndex + 1 }} / {{ flashcards.length }}</span>
          <el-button :disabled="flashcardIndex >= flashcards.length - 1" @click="flashcardIndex++; flashcardFlipped = false">下一张</el-button>
        </div>
      </div>
    </div>

    <!-- 表格 -->
    <div v-if="activeTab === 'list'" class="wb-table-wrap" v-loading="loading">
      <el-empty v-if="list.length === 0 && !loading" description="暂无错题记录" />

      <el-table
        v-else
        :data="list"
        border
        @selection-change="onSelectionChange"
        ref="tableRef"
      >
        <el-table-column type="selection" width="44" />
        <el-table-column label="学科" width="100">
          <template #default="scope">
            <el-tag size="small" type="info">{{ scope.row.subjectName || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="题型" width="88">
          <template #default="scope">
            <el-tag size="small" :type="typeTagType(scope.row.questionType)">
              {{ scope.row.questionType || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="questionStem" label="题干" min-width="260" show-overflow-tooltip />
        <el-table-column label="错误次数" width="90" align="center">
          <template #default="scope">
            <el-tag
              size="small"
              :type="scope.row.wrongCount >= 3 ? 'danger' : scope.row.wrongCount >= 2 ? 'warning' : 'info'"
            >
              {{ scope.row.wrongCount ?? 1 }} 次
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="掌握状态" width="100">
          <template #default="scope">
            <el-tag size="small" :type="scope.row.mastered === 1 ? 'success' : 'warning'">
              {{ scope.row.mastered === 1 ? '已掌握' : '未掌握' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="复习进度" width="160">
          <template #default="scope">
            <div class="review-progress" v-if="scope.row.reviewCount > 0">
              <el-progress :percentage="Math.round((scope.row.reviewCount / 6) * 100)" :stroke-width="6" :show-text="false" style="flex:1;" />
              <span class="review-text">{{ scope.row.reviewCount }}/6 轮</span>
            </div>
            <span v-else class="review-empty">未开始</span>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="150">
          <template #default="scope">
            {{ formatTime(scope.row.createTime) }}
          </template>
        </el-table-column>
          <el-table-column label="操作" width="260" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="openAnalysis(scope.row)">查看解析</el-button>
            <el-button
              link
              :type="scope.row.mastered === 1 ? 'warning' : 'success'"
              @click="toggleMastered(scope.row)"
            >
              {{ scope.row.mastered === 1 ? '标记未掌握' : '标记已掌握' }}
            </el-button>
            <el-button link @click="goToExerciseFromWrong(scope.row)">继续练习</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 全选/反选 -->
      <div class="wb-select-bar" v-if="list.length > 0">
        <el-checkbox
          :model-value="isAllSelected"
          :indeterminate="isIndeterminate"
          @change="toggleSelectAll"
        >全选当前页（{{ list.length }} 题）</el-checkbox>
        <span v-if="selectedIds.length > 0" class="select-count-tip">
          已选 {{ selectedIds.length }} 题
        </span>
      </div>

      <!-- 分页 -->
      <div class="wb-pagination" v-if="pagination.total > 0">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="loadData"
          @size-change="onSizeChange"
        />
      </div>
    </div>

    <!-- 解析对话框 -->
    <el-dialog v-model="analysisVisible" title="错题解析" width="680px">
      <div v-if="activeItem" class="detail-wrap">
        <div class="detail-row">
          <span class="detail-label">学科</span>
          <span class="detail-value">{{ activeItem.subjectName || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">题型</span>
          <el-tag size="small" :type="typeTagType(activeItem.questionType)">{{ activeItem.questionType || '-' }}</el-tag>
        </div>
        <div class="detail-row">
          <span class="detail-label">错误次数</span>
          <el-tag
            size="small"
            :type="activeItem.wrongCount >= 3 ? 'danger' : activeItem.wrongCount >= 2 ? 'warning' : 'info'"
          >
            已错 {{ activeItem.wrongCount ?? 1 }} 次
          </el-tag>
        </div>
        <div class="detail-row">
          <span class="detail-label">题干</span>
          <span class="detail-value stem-text">{{ activeItem.questionStem }}</span>
        </div>
        <div v-if="activeItem.options && activeItem.options.length > 0" class="detail-row">
          <span class="detail-label">选项</span>
          <div class="options-wrap">
            <div
              v-for="opt in activeItem.options"
              :key="opt.label"
              class="option-line"
              :class="{
                'option-is-correct': opt.label === activeItem.correctAnswer,
                'option-is-wrong': opt.label === activeItem.userAnswer && opt.label !== activeItem.correctAnswer
              }"
            >
              <span class="opt-label">{{ opt.label }}.</span>
              <span class="opt-content">{{ opt.content }}</span>
            </div>
          </div>
        </div>
        <div class="detail-row">
          <span class="detail-label">我的答案</span>
          <span class="detail-value text-danger">{{ activeItem.userAnswer || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">正确答案</span>
          <span class="detail-value text-success">{{ activeItem.correctAnswer || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">AI 解析</span>
          <span class="detail-value analysis-text">{{ activeItem.analysis || '-' }}</span>
        </div>
      </div>
    </el-dialog>

    <!-- 重做对话框 -->
    <el-dialog
      v-model="redoVisible"
      title="错题重做"
      width="760px"
      :close-on-click-modal="false"
      @closed="onRedoDialogClosed"
    >
      <!-- 答题阶段 -->
      <div v-if="redoPhase === 'answer'" class="redo-wrap">
        <div class="redo-progress">
          <span>共 {{ redoQuestions.length }} 题，请逐一作答</span>
        </div>

        <div
          v-for="(q, idx) in redoQuestions"
          :key="q.id"
          class="redo-question"
        >
          <div class="redo-q-header">
            <span class="redo-q-num">{{ idx + 1 }}</span>
            <el-tag size="small" :type="typeTagType(q.questionType)" class="redo-q-type">
              {{ q.questionType || '-' }}
            </el-tag>
            <span class="redo-q-subject">{{ q.subjectName }}</span>
          </div>
          <div class="redo-q-stem">{{ q.questionStem }}</div>

          <!-- 选择题（questionType 为 null 时，有 options 也当选择题处理） -->
          <el-radio-group
            v-if="resolveType(q) === '选择题'"
            v-model="redoAnswers[q.id]"
            class="redo-choices"
          >
            <el-radio
              v-for="opt in q.options"
              :key="opt.label"
              :value="opt.label"
              class="redo-choice-item"
            >
              <span class="opt-label-inline">{{ opt.label }}.</span>
              {{ opt.content }}
            </el-radio>
          </el-radio-group>

          <!-- 判断题 -->
          <el-radio-group
            v-else-if="resolveType(q) === '判断题'"
            v-model="redoAnswers[q.id]"
            class="redo-choices"
          >
            <el-radio value="正确" class="redo-choice-item">✅ 正确</el-radio>
            <el-radio value="错误" class="redo-choice-item">❌ 错误</el-radio>
          </el-radio-group>

          <!-- 填空题 -->
          <el-input
            v-else-if="resolveType(q) === '填空题'"
            v-model="redoAnswers[q.id]"
            placeholder="请输入答案"
            class="redo-input"
          />

          <!-- 简答题 -->
          <el-input
            v-else
            v-model="redoAnswers[q.id]"
            type="textarea"
            :rows="3"
            placeholder="请输入你的答案"
            class="redo-input"
          />
        </div>
      </div>

      <!-- 结果阶段 -->
      <div v-else-if="redoPhase === 'result'" class="result-wrap">
        <div class="result-banner" :class="resultBannerClass">
          <div class="result-score">
            <span class="result-num">{{ redoResult.correctCount }}</span>
            <span class="result-total"> / {{ redoResult.totalCount }}</span>
          </div>
          <div class="result-desc">
            {{ resultDesc }}
          </div>
        </div>

        <div class="redo-next-actions">
          <div class="redo-next-title">把复习结果转成下一步动作</div>
          <div class="redo-next-buttons">
            <el-button type="primary" plain @click="goToExerciseFromWrong(activeItem || redoQuestions[0])">继续练习</el-button>
            <el-button plain @click="goToQaFromWrong(activeItem || redoQuestions[0])">去 AI 提问</el-button>
            <el-button plain @click="goToSummaryFromWrong(activeItem || redoQuestions[0])">查看学习总结</el-button>
          </div>
        </div>

        <div
          v-for="item in redoResult.results"
          :key="item.wrongQuestionId"
          class="result-item"
          :class="item.correct ? 'result-correct' : 'result-wrong'"
        >
          <div class="result-item-header">
            <span class="result-icon">{{ item.correct ? '✅' : '❌' }}</span>
            <el-tag size="small" :type="typeTagType(item.questionType)">{{ item.questionType }}</el-tag>
            <span class="result-item-stem" :title="item.questionStem">{{ item.questionStem }}</span>
          </div>
          <div class="result-answers">
            <span class="ans-label">你的答案：</span>
            <span :class="item.correct ? 'text-success' : 'text-danger'">{{ item.userAnswer || '（未作答）' }}</span>
            <span v-if="!item.correct" class="ans-correct-label">正确答案：</span>
            <span v-if="!item.correct" class="text-success">{{ item.correctAnswer }}</span>
          </div>
          <!-- 简答题：显示得分和 AI 点评 -->
          <div v-if="item.questionType === '简答题'" class="result-essay-eval">
            <span class="essay-score-label">AI 评分：</span>
            <span class="essay-score-num" :class="item.correct ? 'text-success' : 'text-danger'">
              {{ item.score ?? '-' }} 分
            </span>
            <span v-if="item.evaluationComment" class="essay-comment">｜ {{ item.evaluationComment }}</span>
          </div>
          <div v-if="!item.correct && item.analysis" class="result-analysis">
            <span class="ana-label">解析：</span>{{ item.analysis }}
          </div>
          <div v-if="item.correct" class="result-mastered-tip">🎉 该题已自动标记为已掌握</div>
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <template v-if="redoPhase === 'answer'">
            <el-button @click="redoVisible = false">取消</el-button>
            <el-button type="primary" :loading="redoSubmitting" @click="submitRedo">提交答案</el-button>
          </template>
          <template v-else>
            <el-button type="primary" @click="redoVisible = false">完成</el-button>
          </template>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listWrongQuestionsApi,
  updateWrongQuestionMasteredApi,
  redoWrongQuestionsApi,
  getWeakAnalysisApi,
  getDueTodayApi,
  exportWrongQuestionsApi,
  generateFlashcardsApi,
} from '../../../api/wrong-question'
import { listEnabledSubjectsApi } from '../../../api/subject'

const route = useRoute()
const router = useRouter()

// ===== 标签页 =====
const activeTab = ref('list')

const onTabChange = (tab) => {
  if (tab === 'analysis' && !analysisData.value) {
    loadWeakAnalysis()
  }
}

function handleExport(format) {
  exportWrongQuestionsApi({
    format,
    subjectId: filterSubjectId.value,
    questionType: filterQuestionType.value,
    mastered: filterMastered.value,
    dueToday: filterDueToday.value
  })
}

// ===== 列表数据 =====
const list = ref([])
const loading = ref(false)
const subjects = ref([])

// ===== 分页 =====
const pagination = ref({ page: 1, size: 20, total: 0 })

const onSizeChange = (newSize) => {
  pagination.value.size = newSize
  pagination.value.page = 1
  loadData()
}

// ===== 筛选（服务端过滤） =====
const filterSubjectId = ref(null)
const filterQuestionType = ref(null)
const filterMastered = ref(null)
const filterDueToday = ref(false)
const routeTopic = computed(() => typeof route.query.topic === 'string' ? route.query.topic.trim() : '')
const activeWrongContext = computed(() => activeItem.value || selectedRows.value[0] || list.value[0] || null)
const activeWrongSubjectId = computed(() => activeWrongContext.value?.subjectId || filterSubjectId.value || null)
const activeWrongTopic = computed(() => {
  const raw = activeWrongContext.value?.questionStem || routeTopic.value
  if (!raw) return ''
  return raw.length > 40 ? `${raw.slice(0, 40)}...` : raw
})

const questionTypes = ['选择题', '判断题', '填空题', '简答题']

function toggleDueToday() {
  filterDueToday.value = !filterDueToday.value
  pagination.value.page = 1
  loadData()
}

watch([filterSubjectId, filterQuestionType, filterMastered], () => {
  pagination.value.page = 1
  loadData()
})

const subjectOptionLabel = (s) => s.name
const typeOptionLabel = (type) => type

// ===== 勾选 =====
const selectedRows = ref([])
const selectedIds = computed(() => selectedRows.value.map(r => r.id))
const isAllSelected = computed(() =>
  list.value.length > 0 && selectedRows.value.length === list.value.length
)
const isIndeterminate = computed(() =>
  selectedRows.value.length > 0 && selectedRows.value.length < list.value.length
)

const tableRef = ref(null)
const onSelectionChange = (rows) => { selectedRows.value = rows }

const toggleSelectAll = (val) => {
  if (val) {
    tableRef.value?.clearSelection()
    list.value.forEach(row => tableRef.value?.toggleRowSelection(row, true))
  } else {
    tableRef.value?.clearSelection()
  }
}

// ===== 解析对话框 =====
const analysisVisible = ref(false)
const activeItem = ref(null)

// ===== 薄弱分析 =====
const analysisData = ref(null)
const analysisLoading = ref(false)

const loadWeakAnalysis = async () => {
  analysisLoading.value = true
  try {
    const res = await getWeakAnalysisApi()
    analysisData.value = res.data || null
  } catch (error) {
    ElMessage.error(error.message || '加载薄弱分析失败')
  } finally {
    analysisLoading.value = false
  }
}

// ===== 闪卡 =====
const flashcards = ref([])
const flashcardIndex = ref(0)
const flashcardFlipped = ref(false)
const flashcardSubjectId = ref(null)
const flashcardLoading = ref(false)

async function loadFlashcards() {
  flashcardLoading.value = true
  try {
    const res = await generateFlashcardsApi({ subjectId: flashcardSubjectId.value })
    flashcards.value = res.data || []
    flashcardIndex.value = 0
    flashcardFlipped.value = false
  } catch (e) {
    ElMessage.error('闪卡生成失败')
  } finally {
    flashcardLoading.value = false
  }
}

// ===== 重做 =====
const redoVisible = ref(false)
const redoPhase = ref('answer')
const redoQuestions = ref([])
const redoAnswers = ref({})
const redoSubmitting = ref(false)
const redoResult = ref(null)

// ===== 工具函数 =====
const formatTime = (value) => {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

const typeTagType = (type) => {
  const map = { '选择题': 'primary', '判断题': 'success', '填空题': 'warning', '简答题': 'danger' }
  return map[type] || 'info'
}

const resolveType = (q) => {
  if (q.questionType) return q.questionType
  if (q.options && q.options.length > 0) return '选择题'
  if (q.correctAnswer === '正确' || q.correctAnswer === '错误') return '判断题'
  return '填空题'
}

const resultDesc = computed(() => {
  if (!redoResult.value) return ''
  const pct = Math.round((redoResult.value.correctCount / redoResult.value.totalCount) * 100)
  if (pct >= 90) return `太厉害了！正确率 ${pct}%，继续保持！`
  if (pct >= 60) return `不错！正确率 ${pct}%，还有提升空间。`
  return `加油！正确率 ${pct}%，多多复习吧。`
})

const resultBannerClass = computed(() => {
  if (!redoResult.value) return ''
  const pct = redoResult.value.correctCount / redoResult.value.totalCount
  if (pct >= 0.9) return 'banner-excellent'
  if (pct >= 0.6) return 'banner-good'
  return 'banner-poor'
})

const buildWrongQuery = (row) => {
  const subjectId = row?.subjectId || activeWrongSubjectId.value
  const topic = row?.questionStem || activeWrongTopic.value
  const query = { source: 'wrong' }
  if (subjectId) {
    query.subjectId = String(subjectId)
  }
  if (topic) {
    query.topic = topic.length > 40 ? `${topic.slice(0, 40)}...` : topic
  }
  return query
}

const goToExerciseFromWrong = (row = null) => {
  router.push({ path: '/student/exercise', query: buildWrongQuery(row) })
}

const goToQaFromWrong = (row = null) => {
  const query = buildWrongQuery(row)
  if (query.topic) {
    query.query = `我在复习错题时卡在“${query.topic}”，请帮我讲清楚并给我一个记忆方法。`
  }
  router.push({ path: '/student/qa', query })
}

const goToSummaryFromWrong = (row = null) => {
  router.push({ path: '/student/summary', query: buildWrongQuery(row) })
}

// ===== 数据加载 =====
const loadData = async () => {
  loading.value = true
  try {
    if (filterDueToday.value) {
      const res = await getDueTodayApi()
      const duelist = res.data || []
      list.value = duelist
      pagination.value.total = duelist.length
      tableRef.value?.clearSelection()
      return
    }
    const params = {
      page: pagination.value.page,
      size: pagination.value.size,
    }
    if (filterSubjectId.value != null) params.subjectId = filterSubjectId.value
    if (filterQuestionType.value != null) params.questionType = filterQuestionType.value
    if (filterMastered.value != null) params.mastered = filterMastered.value

    const res = await listWrongQuestionsApi(params)
    const pageData = res.data || {}
    list.value = pageData.list || []
    pagination.value.total = pageData.total || 0
    tableRef.value?.clearSelection()
  } catch (error) {
    ElMessage.error(error.message || '加载错题失败')
  } finally {
    loading.value = false
  }
}

const loadSubjects = async () => {
  try {
    const res = await listEnabledSubjectsApi()
    subjects.value = res.data || []
    const routeSubjectId = Number(route.query.subjectId)
    if (Number.isFinite(routeSubjectId) && routeSubjectId > 0) {
      filterSubjectId.value = routeSubjectId
    }
  } catch (_) {}
}

// ===== 操作 =====
const openAnalysis = (row) => {
  activeItem.value = row
  analysisVisible.value = true
}

const toggleMastered = async (row) => {
  try {
    const nextMastered = row.mastered === 1 ? 0 : 1
    const res = await updateWrongQuestionMasteredApi(row.id, { mastered: nextMastered })
    const index = list.value.findIndex(item => item.id === row.id)
    if (index >= 0) {
      list.value[index] = res.data
      list.value = [...list.value]
    }
    ElMessage.success(nextMastered === 1 ? '已标记为掌握' : '已标记为未掌握')
  } catch (error) {
    ElMessage.error(error.message || '更新掌握状态失败')
  }
}

const openRedoDialog = () => {
  redoQuestions.value = selectedRows.value.slice()
  redoAnswers.value = {}
  redoPhase.value = 'answer'
  redoResult.value = null
  redoVisible.value = true
}

const onRedoDialogClosed = () => {
  if (redoPhase.value === 'result') {
    loadData()
  }
}

const submitRedo = async () => {
  const unanswered = redoQuestions.value.filter(q => {
    const t = q.questionType
    if (t === '简答题') return false
    return !redoAnswers.value[q.id]
  })
  if (unanswered.length > 0) {
    try {
      await ElMessageBox.confirm(
        `还有 ${unanswered.length} 题未作答，确定提交吗？`,
        '提示',
        { confirmButtonText: '确定提交', cancelButtonText: '继续答题', type: 'warning' }
      )
    } catch {
      return
    }
  }

  redoSubmitting.value = true
  try {
    const answers = redoQuestions.value.map(q => ({
      wrongQuestionId: q.id,
      userAnswer: redoAnswers.value[q.id] || '',
    }))
    const res = await redoWrongQuestionsApi({
      ids: redoQuestions.value.map(q => q.id),
      answers,
    })
    redoResult.value = res.data
    redoPhase.value = 'result'
  } catch (error) {
    ElMessage.error(error.message || '提交失败')
  } finally {
    redoSubmitting.value = false
  }
}

onMounted(() => {
  // 从复习中心跳转过来时，自动开启"今日待复习"筛选
  if (route.query.source === 'review') {
    filterDueToday.value = true
  }
  loadSubjects()
  loadData()
})
</script>

<style scoped>
.wb-root {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* ===== 工具栏 ===== */
.wb-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  background: #fff;
  border-radius: 16px;
  padding: 16px 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.wb-toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.wb-toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.wb-title-wrap {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-right: 8px;
}

.wb-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e1b4b;
}

.wb-subtitle {
  font-size: 12px;
  color: #94a3b8;
}

.filter-select {
  width: 120px;
}

/* 复习进度 */
.review-progress {
  display: flex;
  align-items: center;
  gap: 8px;
}

.review-text {
  font-size: 12px;
  color: #6366f1;
  font-weight: 600;
  white-space: nowrap;
  flex-shrink: 0;
}

.review-empty {
  font-size: 12px;
  color: #94a3b8;
}

/* ===== 表格区域 ===== */
.wb-table-wrap {
  background: #fff;
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.wb-select-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 12px;
  padding: 8px 4px;
  border-top: 1px solid #f1f5f9;
}

.wb-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #f1f5f9;
}

.select-count-tip {
  font-size: 13px;
  color: #6366f1;
  font-weight: 600;
}

/* ===== 解析对话框 ===== */
.detail-wrap {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.detail-label {
  flex-shrink: 0;
  width: 72px;
  font-size: 13px;
  color: #909399;
  padding-top: 2px;
  text-align: right;
}

.detail-value {
  flex: 1;
  font-size: 14px;
  color: #303133;
  line-height: 1.7;
}

.stem-text { white-space: pre-wrap; }

.analysis-text {
  white-space: pre-wrap;
  background: #f8fafc;
  padding: 8px 10px;
  border-radius: 6px;
  display: block;
  font-size: 13px;
}

.options-wrap {
  flex: 1;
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
  color: #606266;
}

.opt-label { font-weight: 600; flex-shrink: 0; min-width: 20px; }

.option-is-correct { background: #f0f9eb; color: #67c23a; }
.option-is-correct .opt-content { color: #67c23a; font-weight: 500; }
.option-is-wrong { background: #fef0f0; color: #f56c6c; }
.option-is-wrong .opt-content { color: #f56c6c; }

.text-success { color: #67c23a; font-weight: 500; }
.text-danger  { color: #f56c6c; font-weight: 500; }

/* ===== 重做对话框 答题阶段 ===== */
.redo-wrap {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-height: 60vh;
  overflow-y: auto;
  padding-right: 4px;
}

.redo-progress {
  font-size: 13px;
  color: #94a3b8;
  background: #f8fafc;
  padding: 8px 14px;
  border-radius: 8px;
}

.redo-question {
  background: #fafbff;
  border: 1px solid #e8eaf6;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.redo-q-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.redo-q-num {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #818cf8);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  flex-shrink: 0;
}

.redo-q-type { flex-shrink: 0; }

.redo-q-subject {
  font-size: 12px;
  color: #94a3b8;
}

.redo-q-stem {
  font-size: 14px;
  color: #1e293b;
  line-height: 1.7;
  white-space: pre-wrap;
}

.redo-choices {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.redo-choice-item {
  padding: 8px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  transition: border-color 0.2s, background 0.2s;
  height: auto;
  align-items: flex-start;
}

.redo-choice-item:hover {
  border-color: #a5b4fc;
  background: #f5f3ff;
}

.opt-label-inline {
  font-weight: 600;
  margin-right: 4px;
}

.redo-input { width: 100%; }

/* ===== 重做 结果阶段 ===== */
.result-wrap {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 62vh;
  overflow-y: auto;
  padding-right: 4px;
}

.result-banner {
  border-radius: 14px;
  padding: 20px 24px;
  display: flex;
  align-items: center;
  gap: 24px;
  margin-bottom: 4px;
}

.banner-excellent { background: linear-gradient(135deg, #6366f1, #818cf8); color: #fff; }
.banner-good      { background: linear-gradient(135deg, #10b981, #34d399); color: #fff; }
.banner-poor      { background: linear-gradient(135deg, #f59e0b, #fbbf24); color: #fff; }

.result-score {
  display: flex;
  align-items: baseline;
  gap: 2px;
}

.result-num   { font-size: 48px; font-weight: 800; line-height: 1; }
.result-total { font-size: 18px; opacity: 0.85; }

.result-desc {
  font-size: 15px;
  font-weight: 600;
  opacity: 0.95;
}

.result-item {
  border-radius: 10px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
}

.result-correct { background: #f0fdf4; border: 1px solid #bbf7d0; }
.result-wrong   { background: #fff7f7; border: 1px solid #fecaca; }

.result-item-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.result-icon { font-size: 16px; flex-shrink: 0; }

.result-item-stem {
  font-size: 13px;
  color: #374151;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.result-answers {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  padding-left: 24px;
}

.ans-label, .ans-correct-label {
  color: #94a3b8;
  font-size: 12px;
}

.result-analysis {
  font-size: 12px;
  color: #6b7280;
  padding-left: 24px;
  line-height: 1.6;
}

.ana-label { color: #94a3b8; }

.result-mastered-tip {
  font-size: 12px;
  color: #10b981;
  padding-left: 24px;
}

.result-essay-eval {
  display: flex;
  align-items: center;
  gap: 4px;
  padding-left: 24px;
  font-size: 13px;
}

.essay-score-label { color: #94a3b8; }
.essay-score-num   { font-weight: 700; font-size: 15px; }
.essay-comment     { color: #64748b; font-size: 12px; }

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* ===== 标签页 ===== */
.wb-tabs {
  margin: 0;
}

:deep(.el-tabs__header) {
  margin: 0;
}

:deep(.el-tabs__nav-wrap::after) {
  display: none;
}

/* ===== 薄弱分析 ===== */
.wb-analysis-wrap {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  min-height: 200px;
}

.analysis-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.analysis-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

@media (max-width: 768px) {
  .analysis-grid {
    grid-template-columns: 1fr;
  }
}

.analysis-card {
  background: #f8fafc;
  border-radius: 12px;
  padding: 16px;
  border: 1px solid #e2e8f0;
}

.analysis-card-title {
  font-size: 14px;
  font-weight: 700;
  color: #1e1b4b;
  margin-bottom: 14px;
}

.dist-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.dist-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.dist-label {
  flex-shrink: 0;
  width: 80px;
  font-size: 13px;
  color: #374151;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dist-bar {
  flex: 1;
}

.dist-count {
  flex-shrink: 0;
  font-size: 12px;
  color: #6b7280;
  width: 44px;
  text-align: right;
}

.analysis-ai-block {
  background: linear-gradient(135deg, #f0f4ff, #faf5ff);
  border-radius: 12px;
  padding: 18px 20px;
  border: 1px solid #e0e7ff;
}

.analysis-next-actions {
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid rgba(99, 102, 241, 0.12);
}

.analysis-next-title {
  font-size: 13px;
  font-weight: 600;
  color: #374151;
}

.analysis-next-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.ai-advice-text {
  font-size: 14px;
  color: #374151;
  line-height: 1.8;
  white-space: pre-wrap;
}

/* ===== 闪卡复习 ===== */
.flashcard-section {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.flashcard-controls {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.flashcard-empty {
  padding: 40px 0;
}

.flashcard-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.flashcard-card {
  width: 400px;
  min-height: 250px;
  perspective: 1000px;
  cursor: pointer;
  position: relative;
}

.flashcard-front,
.flashcard-back {
  width: 100%;
  min-height: 250px;
  border-radius: 16px;
  padding: 24px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  backface-visibility: hidden;
  transition: transform 0.6s;
  position: absolute;
  top: 0;
  left: 0;
}

.flashcard-front {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
}

.flashcard-back {
  background: #fff;
  border: 2px solid #6366f1;
  transform: rotateY(180deg);
}

.flashcard-card.flipped .flashcard-front {
  transform: rotateY(180deg);
}

.flashcard-card.flipped .flashcard-back {
  transform: rotateY(0);
}

.flashcard-label {
  font-size: 12px;
  opacity: 0.7;
  margin-bottom: 12px;
}

.flashcard-text {
  font-size: 15px;
  line-height: 1.6;
  white-space: pre-wrap;
}

.flashcard-hint {
  font-size: 12px;
  opacity: 0.5;
  margin-top: 16px;
  text-align: center;
}

.flashcard-nav {
  display: flex;
  align-items: center;
  gap: 16px;
}

.flashcard-count {
  font-size: 14px;
  color: #6b7280;
}
</style>
