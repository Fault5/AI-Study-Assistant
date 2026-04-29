<template>
  <div class="class-detail">
    <div class="page-header">
      <el-button text @click="$router.push('/teacher/class')">← 返回班级列表</el-button>
      <h2>{{ classInfo.name }}</h2>
      <div class="invite-code-box">
        邀请码: <span class="code">{{ classInfo.inviteCode }}</span>
        <el-button size="small" @click="copyCode">复制</el-button>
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
        <div class="info-icon">📝</div>
        <div class="info-content">
          <div class="info-value">{{ classInfo.memberCount }}</div>
          <div class="info-label">成员数量</div>
        </div>
      </div>
    </div>

    <!-- 学生列表 -->
    <div class="section">
      <h3>学生列表</h3>
      <el-table :data="members" style="width: 100%" v-if="members.length > 0">
        <el-table-column prop="nickname" label="姓名" />
        <el-table-column prop="role" label="角色">
          <template #default="{ row }">
            <el-tag v-if="row.role === 'OWNER'" type="warning">组长</el-tag>
            <el-tag v-else type="info">学生</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="joinedAt" label="加入时间" />
      </el-table>
      <div v-else class="empty-table">
        暂无学生加入该班级
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getClassDetailApi, getClassMembersApi } from '@/api/studyclass'

const route = useRoute()
const classId = route.params.id
const classInfo = ref({})
const members = ref([])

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

onMounted(() => {
  fetchData()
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
</style>
