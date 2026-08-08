<template>
  <div class="points-center">
    <div class="points-header">
      <div class="points-card">
        <div class="points-level">
          <span class="level-badge">Lv.{{ pointsInfo.level }}</span>
          <span class="level-title">{{ pointsInfo.levelTitle }}</span>
        </div>
        <div class="points-value">
          <span class="points-num">{{ pointsInfo.points }}</span>
          <span class="points-label">当前积分</span>
        </div>
        <div class="points-progress">
          <el-progress :percentage="progressPercentage" :stroke-width="10" />
          <div class="progress-text">
            再获得 {{ nextLevelPoints - pointsInfo.points }} 积分即可升至 Lv.{{ pointsInfo.level + 1 }}
          </div>
        </div>
        <div class="total-points">
          历史累计: {{ pointsInfo.totalPoints }} 积分
        </div>
      </div>
    </div>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="积分明细" name="logs">
        <div class="logs-list" v-loading="loading">
          <div v-if="logs.length === 0" class="empty-state">暂无积分记录</div>
          <div v-for="log in logs" :key="log.id" class="log-item">
            <div class="log-info">
              <div class="log-desc">{{ log.description || getTypeName(log.type) }}</div>
              <div class="log-time">{{ log.createdAt }}</div>
            </div>
            <div class="log-points" :class="{ positive: log.points > 0, negative: log.points < 0 }">
              {{ log.points > 0 ? '+' : '' }}{{ log.points }}
            </div>
          </div>
          <div class="log-pagination" style="margin-top: 16px; display: flex; justify-content: center;">
            <el-pagination
              v-model:current-page="logPage"
              :page-size="logPageSize"
              layout="prev, pager, next"
              :total="logTotal"
              @current-change="fetchLogs"
            />
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="我的成就" name="achievements">
        <div class="achievements-grid">
          <div v-for="ach in achievements" :key="ach.id" class="achievement-item" :class="{ earned: ach.earned }">
            <div class="achievement-icon">{{ ach.iconUrl || '🏅' }}</div>
            <div class="achievement-name">{{ ach.name }}</div>
            <div class="achievement-desc">{{ ach.description }}</div>
            <div class="achievement-reward">+{{ ach.pointsReward }}积分</div>
            <div v-if="ach.earned" class="achievement-earned">
              <span>已获得</span>
              <span>{{ ach.earnedAt }}</span>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getPointsInfoApi, getPointLogsApi, getAchievementsApi } from '@/api/points'

const activeTab = ref('logs')
const pointsInfo = ref({
  points: 0,
  level: 1,
  levelTitle: '初学者',
  totalPoints: 0,
  nextLevelPoints: 100
})
const logs = ref([])
const achievements = ref([])
const loading = ref(false)
const logPage = ref(1)
const logTotal = ref(0)
const logPageSize = 20

const progressPercentage = computed(() => {
  const current = pointsInfo.value.points
  const range = pointsInfo.value.nextLevelPoints - (pointsInfo.value.points - pointsInfo.value.points % 100)
  if (range <= 0) return 100
  return Math.min((current % 100) / 100 * 100, 100)
})

const nextLevelPoints = computed(() => {
  return pointsInfo.value.nextLevelPoints || 100
})

function getTypeName(type) {
  const names = {
    EXERCISE: '练习奖励',
    WRONG_REVIEW: '错题复习',
    DAILY_LOGIN: '每日打卡',
    SUMMARY: '学习总结',
    ACHIEVEMENT: '成就奖励'
  }
  return names[type] || '积分变动'
}

async function fetchPointsInfo() {
  try {
    const res = await getPointsInfoApi()
    pointsInfo.value = res.data
  } catch (e) {
    // ignore
  }
}

async function fetchLogs() {
  loading.value = true
  try {
    const res = await getPointLogsApi({ page: logPage.value, size: logPageSize })
    logs.value = res.data
    // Backend returns a flat list, estimate total for pagination
    if (res.data.length < logPageSize) {
      logTotal.value = (logPage.value - 1) * logPageSize + res.data.length
    } else {
      logTotal.value = logPage.value * logPageSize + 1
    }
  } catch (e) {
    ElMessage.error('获取积分记录失败')
  } finally {
    loading.value = false
  }
}

async function fetchAchievements() {
  try {
    const res = await getAchievementsApi()
    achievements.value = res.data
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  fetchPointsInfo()
  fetchLogs()
  fetchAchievements()
})
</script>

<style scoped>
.points-center {
  padding: 20px;
}

.points-header {
  margin-bottom: 24px;
}

.points-card {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border-radius: 20px;
  padding: 28px;
  color: #fff;
  box-shadow: 0 8px 32px rgba(99, 102, 241, 0.3);
}

.points-level {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.level-badge {
  background: rgba(255, 255, 255, 0.2);
  padding: 4px 12px;
  border-radius: 20px;
  font-weight: 700;
  font-size: 14px;
}

.level-title {
  font-size: 16px;
  opacity: 0.9;
}

.points-value {
  text-align: center;
  margin-bottom: 20px;
}

.points-num {
  font-size: 56px;
  font-weight: 900;
  display: block;
  line-height: 1;
}

.points-label {
  font-size: 14px;
  opacity: 0.8;
}

.points-progress {
  margin-bottom: 12px;
}

.progress-text {
  font-size: 12px;
  opacity: 0.8;
  margin-top: 8px;
  text-align: center;
}

.total-points {
  text-align: center;
  font-size: 13px;
  opacity: 0.8;
}

.logs-list {
  margin-top: 16px;
}

.log-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 0;
  border-bottom: 1px solid #f0f0f0;
}

.log-info {
  flex: 1;
}

.log-desc {
  color: #374151;
  font-weight: 500;
  margin-bottom: 4px;
}

.log-time {
  color: #9ca3af;
  font-size: 12px;
}

.log-points {
  font-size: 18px;
  font-weight: 700;
}

.log-points.positive {
  color: #10b981;
}

.log-points.negative {
  color: #ef4444;
}

.achievements-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.achievement-item {
  background: #fff;
  border: 1px solid #eee;
  border-radius: 16px;
  padding: 20px;
  text-align: center;
  transition: all 0.2s;
}

.achievement-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.achievement-item.earned {
  background: linear-gradient(135deg, #f0fdf4, #dcfce7);
  border-color: #86efac;
}

.achievement-icon {
  font-size: 40px;
  margin-bottom: 12px;
}

.achievement-name {
  font-weight: 700;
  color: #1e1b4b;
  margin-bottom: 4px;
}

.achievement-desc {
  font-size: 12px;
  color: #6b7280;
  margin-bottom: 8px;
}

.achievement-reward {
  font-size: 13px;
  color: #10b981;
  font-weight: 600;
}

.achievement-earned {
  margin-top: 8px;
  font-size: 11px;
  color: #6b7280;
  display: flex;
  flex-direction: column;
}

.empty-state {
  text-align: center;
  padding: 40px;
  color: #9ca3af;
}
</style>
