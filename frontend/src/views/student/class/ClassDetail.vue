<template>
  <div class="class-detail">
    <div class="page-header">
      <el-button text @click="$router.push('/student/class')">← 返回班级列表</el-button>
      <h2>{{ classInfo.name || '班级详情' }}</h2>
      <div class="invite-code-box" v-if="classInfo.inviteCode">
        邀请码: <span class="code">{{ classInfo.inviteCode }}</span>
      </div>
    </div>

    <div class="info-cards">
      <div class="info-card">
        <div class="info-icon">👥</div>
        <div class="info-content">
          <div class="info-value">{{ members.length }}</div>
          <div class="info-label">班级成员</div>
        </div>
      </div>
      <div class="info-card">
        <div class="info-icon">🧑‍🏫</div>
        <div class="info-content">
          <div class="info-value">{{ classInfo.creatorName || '-' }}</div>
          <div class="info-label">班级创建者</div>
        </div>
      </div>
    </div>

    <el-card class="section">
      <template #header>
        <div class="section-header">
          <span>班级成员</span>
          <div class="section-actions">
            <el-select v-model="reportType" size="small" style="width: 120px" @change="fetchReport">
              <el-option label="日报" value="DAY" />
              <el-option label="周报" value="WEEK" />
              <el-option label="月报" value="MONTH" />
            </el-select>
            <el-button size="small" @click="$router.push(`/student/class/${classId}/community`)">班级互动</el-button>
            <el-button size="small" @click="fetchData">刷新</el-button>
            <el-button size="small" type="danger" @click="leaveClass">退出班级</el-button>
          </div>
        </div>
      </template>

      <el-table :data="members" style="width: 100%" v-if="members.length > 0">
        <el-table-column prop="nickname" label="姓名" />
        <el-table-column prop="role" label="角色" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.role === 'OWNER'" type="warning">组长</el-tag>
            <el-tag v-else type="info">成员</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="joinedAt" label="加入时间" width="180" />
      </el-table>
      <el-empty v-else description="暂无成员" />
    </el-card>

    <el-card class="section" v-if="report && report.id">
      <template #header>
        <div class="section-header">
          <span>班级学习报告（{{ report.reportType }}）</span>
          <span class="report-time">{{ report.startDate }} ~ {{ report.endDate }}</span>
        </div>
      </template>
      <pre class="report-content">{{ report.content }}</pre>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getClassDetailApi, getClassMembersApi, getClassReportApi, leaveClassApi } from '@/api/studyclass'

const route = useRoute()
const router = useRouter()
const classId = route.params.id
const classInfo = ref({})
const members = ref([])
const report = ref(null)
const reportType = ref('WEEK')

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

async function fetchReport() {
  try {
    const res = await getClassReportApi(classId, { reportType: reportType.value })
    report.value = res.data || null
  } catch {
    report.value = null
  }
}

async function leaveClass() {
  try {
    await ElMessageBox.confirm('确定要退出该班级吗？退出后将无法查看班级内容。', '退出班级', {
      confirmButtonText: '确定退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await leaveClassApi(classId)
    ElMessage.success('已退出班级')
    router.push('/student/class')
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '退出失败')
    }
  }
}

onMounted(async () => {
  await fetchData()
  await fetchReport()
})
</script>

<style scoped>
.class-detail {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  color: #1e1b4b;
}

.invite-code-box {
  color: #6b7280;
  font-size: 14px;
}

.code {
  font-family: monospace;
  color: #2563eb;
  background: #eff6ff;
  padding: 3px 8px;
  border-radius: 6px;
}

.info-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
}

.info-card {
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.info-icon { font-size: 24px; }
.info-value { font-size: 18px; font-weight: 700; color: #1e1b4b; }
.info-label { font-size: 12px; color: #6b7280; }

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.report-time {
  font-size: 12px;
  color: #94a3b8;
}

.report-content {
  margin: 0;
  white-space: pre-wrap;
  background: #f8fafc;
  border-radius: 8px;
  padding: 12px;
  font-size: 13px;
  color: #334155;
}
</style>
