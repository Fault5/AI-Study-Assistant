<template>
  <div class="class-list">
    <div class="page-header">
      <h2>我的班级</h2>
      <div class="header-actions">
        <el-button type="primary" @click="showJoinDialog = true">加入班级</el-button>
        <el-button type="primary" @click="showCreateDialog = true">创建班级</el-button>
      </div>
    </div>

    <div v-if="classes.length === 0" class="empty-state">
      <div class="empty-icon">👥</div>
      <div class="empty-text">您还没有加入任何班级</div>
      <el-button type="primary" @click="showJoinDialog = true">加入班级</el-button>
    </div>

    <div v-else class="class-grid">
      <div v-for="cls in classes" :key="cls.id" class="class-card" @click="goToDetail(cls.id)">
        <div class="class-header">
          <div class="class-icon">👥</div>
          <div class="class-info">
            <div class="class-name">{{ cls.name }}</div>
            <div class="class-member-count">{{ cls.memberCount }} 名成员</div>
          </div>
        </div>
        <div class="class-desc">{{ cls.description || '暂无描述' }}</div>
        <div class="class-footer">
          <div class="class-creator">创建者: {{ cls.creatorName }}</div>
          <el-tag v-if="cls.isOwner" type="warning" size="small">我是组长</el-tag>
        </div>
      </div>
    </div>

    <el-dialog v-model="showJoinDialog" title="加入班级" width="400px">
      <el-form @submit.prevent="handleJoin">
        <el-form-item label="邀请码">
          <el-input v-model="joinCode" placeholder="请输入6位邀请码" maxlength="6" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showJoinDialog = false">取消</el-button>
        <el-button type="primary" @click="handleJoin">加入</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showCreateDialog" title="创建班级" width="400px">
      <el-form @submit.prevent="handleCreate">
        <el-form-item label="班级名称" required>
          <el-input v-model="createForm.name" placeholder="请输入班级名称" />
        </el-form-item>
        <el-form-item label="班级描述">
          <el-input v-model="createForm.description" type="textarea" placeholder="请输入班级描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMyClassesApi, joinClassApi, createClassApi } from '@/api/studyclass'

const router = useRouter()
const classes = ref([])
const showJoinDialog = ref(false)
const showCreateDialog = ref(false)
const joinCode = ref('')
const createForm = ref({
  name: '',
  description: ''
})

async function fetchClasses() {
  try {
    const res = await getMyClassesApi()
    classes.value = res.data
  } catch (e) {
    ElMessage.error('获取班级列表失败')
  }
}

async function handleJoin() {
  if (!joinCode.value || joinCode.value.length !== 6) {
    ElMessage.warning('请输入6位邀请码')
    return
  }
  try {
    await joinClassApi({ inviteCode: joinCode.value })
    ElMessage.success('加入成功')
    showJoinDialog.value = false
    joinCode.value = ''
    fetchClasses()
  } catch (e) {
    ElMessage.error(e.message || '加入失败')
  }
}

async function handleCreate() {
  if (!createForm.value.name) {
    ElMessage.warning('请输入班级名称')
    return
  }
  try {
    await createClassApi(createForm.value)
    ElMessage.success('创建成功')
    showCreateDialog.value = false
    createForm.value = { name: '', description: '' }
    fetchClasses()
  } catch (e) {
    ElMessage.error('创建失败')
  }
}

function goToDetail(id) {
  router.push(`/student/class/${id}`)
}

onMounted(() => {
  fetchClasses()
})
</script>

<style scoped>
.class-list {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  color: #1e1b4b;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.class-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.class-card {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  border: 1px solid #eee;
  cursor: pointer;
  transition: all 0.2s;
}

.class-card:hover {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.class-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.class-icon {
  font-size: 36px;
}

.class-name {
  font-size: 16px;
  font-weight: 700;
  color: #1e1b4b;
}

.class-member-count {
  font-size: 13px;
  color: #6b7280;
}

.class-desc {
  color: #6b7280;
  font-size: 13px;
  margin-bottom: 12px;
  line-height: 1.5;
}

.class-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.class-creator {
  font-size: 12px;
  color: #9ca3af;
}

.empty-state {
  text-align: center;
  padding: 80px 20px;
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
}

.empty-text {
  color: #6b7280;
  margin-bottom: 20px;
}
</style>
