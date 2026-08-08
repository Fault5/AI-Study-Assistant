<template>
  <div class="rc-root">
    <!-- 汇总卡片 -->
    <div class="rc-summary">
      <div class="rc-summary-card rc-summary-total">
        <div class="rc-summary-icon">📅</div>
        <div class="rc-summary-info">
          <div class="rc-summary-num">{{ dueList.length }}</div>
          <div class="rc-summary-label">今日待复习</div>
        </div>
      </div>
      <div class="rc-summary-card rc-summary-overdue">
        <div class="rc-summary-icon">⏰</div>
        <div class="rc-summary-info">
          <div class="rc-summary-num">{{ overdueCount }}</div>
          <div class="rc-summary-label">已逾期</div>
        </div>
      </div>
    </div>

    <!-- 列表区域 -->
    <div class="rc-list-wrap" v-loading="loading">
      <el-empty v-if="dueList.length === 0 && !loading" description="暂无待复习任务，太棒了！" />

      <div v-else class="rc-list">
        <div
          v-for="item in dueList"
          :key="item.id"
          class="rc-card"
        >
          <div class="rc-card-header">
            <el-tag size="small" type="info">{{ item.subjectName || '未分类' }}</el-tag>
            <el-tag
              size="small"
              :type="isOverdue(item.nextReviewDate) ? 'danger' : 'warning'"
            >
              {{ isOverdue(item.nextReviewDate) ? '已逾期' : '今日待复习' }}
            </el-tag>
          </div>

          <div class="rc-card-stem">{{ item.questionStem }}</div>

          <div class="rc-card-meta">
            <span class="rc-meta-item">
              <span class="rc-meta-icon">🔄</span>
              已复习 {{ item.reviewCount ?? 0 }} 次
            </span>
            <span class="rc-meta-item">
              <span class="rc-meta-icon">📅</span>
              下次复习：{{ formatDate(item.nextReviewDate) }}
            </span>
            <span class="rc-meta-item" v-if="item.wrongCount">
              <span class="rc-meta-icon">❌</span>
              错误 {{ item.wrongCount }} 次
            </span>
          </div>

          <div class="rc-card-actions">
            <el-button
              type="primary"
              size="small"
              @click="startReview(item)"
            >
              开始复习
            </el-button>
            <el-button
              size="small"
              @click="goToQa(item)"
            >
              AI 问答
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getDueReviewTasksApi } from '../../../api/review'

const router = useRouter()

const dueList = ref([])
const loading = ref(false)

const today = new Date().toISOString().slice(0, 10)

const overdueCount = computed(() =>
  dueList.value.filter(item => isOverdue(item.nextReviewDate)).length
)

const isOverdue = (dateStr) => {
  if (!dateStr) return false
  return String(dateStr).slice(0, 10) < today
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return String(dateStr).slice(0, 10)
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDueReviewTasksApi()
    dueList.value = res.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载复习任务失败')
  } finally {
    loading.value = false
  }
}

const startReview = (item) => {
  router.push({
    path: '/student/wrong',
    query: { source: 'review', subjectId: item.subjectId }
  })
}

const goToQa = (item) => {
  const topic = item.questionStem
  const query = { source: 'review' }
  if (item.subjectId) query.subjectId = String(item.subjectId)
  if (topic) {
    query.topic = topic.length > 40 ? `${topic.slice(0, 40)}...` : topic
    query.query = `我在复习时遇到"${query.topic}"，请帮我讲解并给出记忆方法。`
  }
  router.push({ path: '/student/qa', query })
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.rc-root {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* ===== 汇总卡片 ===== */
.rc-summary {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.rc-summary-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 24px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.rc-summary-icon {
  font-size: 36px;
  flex-shrink: 0;
}

.rc-summary-num {
  font-size: 32px;
  font-weight: 800;
  line-height: 1;
}

.rc-summary-label {
  font-size: 13px;
  color: #64748b;
  margin-top: 4px;
}

.rc-summary-total .rc-summary-num {
  color: #6366f1;
}

.rc-summary-overdue .rc-summary-num {
  color: #ef4444;
}

/* ===== 列表区域 ===== */
.rc-list-wrap {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  min-height: 200px;
}

.rc-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.rc-card {
  background: #fafbff;
  border: 1px solid #e8eaf6;
  border-radius: 14px;
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.rc-card:hover {
  border-color: #a5b4fc;
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.1);
}

.rc-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rc-card-stem {
  font-size: 15px;
  color: #1e293b;
  line-height: 1.7;
  white-space: pre-wrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
}

.rc-card-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.rc-meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #64748b;
}

.rc-meta-icon {
  font-size: 14px;
}

.rc-card-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

/* ===== 响应式 ===== */
@media (max-width: 640px) {
  .rc-summary {
    grid-template-columns: 1fr;
  }

  .rc-card-meta {
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
  }
}
</style>
