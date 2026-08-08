<template>
  <div class="class-detail">
    <div class="page-header">
      <el-button text @click="$router.push('/teacher/class')">← 返回班级列表</el-button>
      <h2>{{ classInfo.name }}</h2>
      <el-button type="primary" size="small" @click="assignDialogVisible = true">📋 布置练习</el-button>
      <div class="invite-code-box">
        邀请码: <span class="code">{{ classInfo.inviteCode }}</span>
        <el-button size="small" @click="copyCode">复制</el-button>
      </div>
    </div>

    <el-dialog v-model="assignDialogVisible" title="布置练习" width="560px">
      <el-form label-width="80px">
        <el-form-item label="练习标题">
          <el-input v-model="assignForm.title" placeholder="如：第三章课后练习" />
        </el-form-item>
        <el-form-item label="练习说明">
          <el-input v-model="assignForm.description" type="textarea" :rows="3" placeholder="输入练习要求和说明..." />
        </el-form-item>
        <el-divider content-position="left">练习参数</el-divider>
        <el-form-item label="学科">
          <el-select v-model="assignForm.subjectId" filterable placeholder="选择学科" style="width: 100%">
            <el-option
              v-for="s in subjects"
              :key="s.id"
              :label="s.name"
              :value="s.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点">
          <el-input v-model="assignForm.topic" placeholder="如：二次函数、光合作用" />
        </el-form-item>
        <el-form-item label="题型">
          <el-select v-model="assignForm.questionType" clearable placeholder="不限" style="width: 100%">
            <el-option label="选择题" value="选择题" />
            <el-option label="判断题" value="判断题" />
            <el-option label="填空题" value="填空题" />
            <el-option label="简答题" value="简答题" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="assignForm.difficulty" clearable placeholder="不限" style="width: 100%">
            <el-option label="简单" value="简单" />
            <el-option label="中等" value="中等" />
            <el-option label="困难" value="困难" />
          </el-select>
        </el-form-item>
        <el-form-item label="题数">
          <el-input-number v-model="assignForm.questionCount" :min="1" :max="50" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="assignLoading" @click="submitAssignment">确认布置</el-button>
      </template>
    </el-dialog>

    <div class="info-cards">
      <div class="info-card">
        <div class="info-icon">👥</div>
        <div class="info-content">
          <div class="info-value">{{ members.length }}</div>
          <div class="info-label">班级成员</div>
        </div>
      </div>
      <div class="info-card">
        <div class="info-icon">📝</div>
        <div class="info-content">
          <div class="info-value">{{ classInfo.memberCount }}</div>
          <div class="info-label">成员数量</div>
        </div>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="detail-tabs">
      <el-tab-pane label="学生列表" name="members">
        <el-table :data="members" style="width: 100%" v-if="members.length > 0">
          <el-table-column prop="nickname" label="姓名" />
          <el-table-column prop="role" label="角色">
            <template #default="{ row }">
              <el-tag v-if="row.role === 'OWNER'" type="warning">组长</el-tag>
              <el-tag v-else type="info">学生</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="joinedAt" label="加入时间" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-popconfirm v-if="row.role !== 'OWNER'" title="确定移除此学生？" @confirm="kickMember(row.userId)">
                <template #reference>
                  <el-button type="danger" size="small" text>移除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
        <div v-else class="empty-table">暂无学生加入该班级</div>
      </el-tab-pane>

      <el-tab-pane label="学情统计" name="stats">
        <div v-if="statsLoading" class="empty-table">加载中...</div>
        <div v-else-if="classStats" class="stats-grid">
          <div class="stat-card">
            <div class="stat-icon">👥</div>
            <div class="stat-info">
              <div class="stat-value">{{ classStats.totalMembers ?? members.length }}</div>
              <div class="stat-label">班级人数</div>
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-icon">📝</div>
            <div class="stat-info">
              <div class="stat-value">{{ classStats.totalExercises ?? 0 }}</div>
              <div class="stat-label">布置练习数</div>
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-icon">✅</div>
            <div class="stat-info">
              <div class="stat-value">{{ classStats.totalSubmissions ?? 0 }}</div>
              <div class="stat-label">总提交次数</div>
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-icon">📊</div>
            <div class="stat-info">
              <div class="stat-value">{{ classStats.avgScore != null ? classStats.avgScore + '分' : '-' }}</div>
              <div class="stat-label">平均分</div>
            </div>
          </div>
        </div>
        <div v-else class="empty-table">暂无学情数据</div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getClassDetailApi, getClassMembersApi, kickClassMemberApi } from '@/api/studyclass'
import { listEnabledSubjectsApi } from '@/api/subject'
import request from '@/api/request'

const route = useRoute()
const classId = route.params.id
const classInfo = ref({})
const members = ref([])
const assignDialogVisible = ref(false)
const assignLoading = ref(false)
const assignForm = ref({
  title: '',
  description: '',
  subjectId: null,
  subjectName: '',
  topic: '',
  questionType: '',
  difficulty: '',
  questionCount: 10
})
const activeTab = ref('members')
const statsLoading = ref(false)
const classStats = ref(null)
const subjects = ref([])

async function fetchData() {
  try {
    const [detailRes, membersRes] = await Promise.all([
      getClassDetailApi(classId),
      getClassMembersApi(classId)
    ])
    classInfo.value = detailRes.data || {}
    members.value = membersRes.data || []
  } catch (e) {
    ElMessage.error('获取班级信息失败')
  }
}

function copyCode() {
  navigator.clipboard.writeText(classInfo.value.inviteCode)
  ElMessage.success('邀请码已复制')
}

async function kickMember(userId) {
  try {
    await kickClassMemberApi(classId, userId)
    ElMessage.success('移除成功')
    await fetchData()
  } catch (e) {
    ElMessage.error(e.message || '移除失败')
  }
}

async function loadStats() {
  statsLoading.value = true
  try {
    const res = await request.get(`/classes/${classId}/stats`)
    classStats.value = res.data || null
  } catch (e) {
    // 接口不存在时静默处理
    classStats.value = null
  } finally {
    statsLoading.value = false
  }
}

async function submitAssignment() {
  if (!assignForm.value.title) {
    ElMessage.warning('请输入练习标题')
    return
  }
  assignLoading.value = true
  try {
    const selectedSubject = subjects.value.find(s => s.id === assignForm.value.subjectId)
    await request.post(`/classes/${classId}/assign-exercise`, {
      title: assignForm.value.title,
      description: assignForm.value.description,
      subjectId: assignForm.value.subjectId,
      subjectName: selectedSubject?.name || '',
      topic: assignForm.value.topic,
      questionType: assignForm.value.questionType,
      difficulty: assignForm.value.difficulty,
      questionCount: assignForm.value.questionCount
    })
    ElMessage.success('布置成功，已通知全班学生')
    assignDialogVisible.value = false
    assignForm.value = {
      title: '', description: '', subjectId: null, subjectName: '',
      topic: '', questionType: '', difficulty: '', questionCount: 10
    }
  } catch (e) {
    ElMessage.error('布置失败')
  } finally {
    assignLoading.value = false
  }
}

watch(activeTab, (tab) => {
  if (tab === 'stats' && !classStats.value) {
    loadStats()
  }
})

async function loadSubjects() {
  try {
    const res = await listEnabledSubjectsApi()
    subjects.value = res.data || []
  } catch (e) {
    // 静默处理
  }
}

onMounted(() => {
  fetchData()
  loadSubjects()
})
</script>

<style scoped>
.class-detail {
  padding: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  color: #1e3a5f;
  flex: 1;
}

.invite-code-box {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #6b7280;
}

.invite-code-box .code {
  font-family: monospace;
  font-weight: 600;
  color: #2563eb;
  background: #eff6ff;
  padding: 4px 8px;
  border-radius: 4px;
}

.info-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.info-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.info-icon {
  font-size: 28px;
}

.info-value {
  font-size: 24px;
  font-weight: 700;
  color: #1e3a5f;
}

.info-label {
  font-size: 13px;
  color: #6b7280;
}

.section {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.section h3 {
  margin: 0 0 16px 0;
  font-size: 16px;
  color: #1e3a5f;
}

.empty-table {
  text-align: center;
  padding: 40px;
  color: #9ca3af;
}

.detail-tabs {
  background: #fff;
  border-radius: 16px;
  padding: 16px 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
  padding: 16px 0;
}

.stat-card {
  background: #f8fafc;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  border: 1px solid #e2e8f0;
}

.stat-icon {
  font-size: 28px;
}

.stat-value {
  font-size: 22px;
  font-weight: 700;
  color: #1e3a5f;
}

.stat-label {
  font-size: 13px;
  color: #6b7280;
}
</style>
