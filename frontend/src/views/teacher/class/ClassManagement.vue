<template>
  <div class="class-management">
    <div class="page-header">
      <h2>班级管理</h2>
      <div class="header-actions">
        <el-button type="primary" @click="showCreateDialog = true">创建班级</el-button>
      </div>
    </div>

    <div v-if="classes.length === 0" class="empty-state">
      <div class="empty-icon">🏫</div>
      <div class="empty-text">您还没有创建任何班级</div>
      <el-button type="primary" @click="showCreateDialog = true">创建班级</el-button>
    </div>

    <div v-else class="class-grid">
      <div v-for="cls in classes" :key="cls.id" class="class-card">
        <div class="class-header" @click="goToDetail(cls.id)">
          <div class="class-icon">👥</div>
          <div class="class-info">
            <div class="class-name">{{ cls.name }}</div>
            <div class="class-member-count">{{ cls.memberCount }} 名成员</div>
          </div>
        </div>
        <div class="class-desc">{{ cls.description || '暂无描述' }}</div>
        <div class="class-footer">
          <div class="invite-code">
            邀请码: <span class="code">{{ cls.inviteCode }}</span>
            <el-button size="small" text @click="copyCode(cls.inviteCode)">复制</el-button>
          </div>
          <div class="actions">
            <el-button size="small" type="danger" @click="handleDelete(cls)">删除</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 创建班级对话框 -->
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyClassesApi, createClassApi, deleteClassApi } from '@/api/studyclass'

const router = useRouter()
const classes = ref([])
const showCreateDialog = ref(false)
const createForm = ref({
  name: '',
  description: ''
})

async function fetchClasses() {
  try {
    const res = await getMyClassesApi()
    classes.value = res.data || []
  } catch (e) {
    ElMessage.error('获取班级列表失败')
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
    ElMessage.error(e.message || '创建失败')
  }
}

async function handleDelete(cls) {
  try {
    await ElMessageBox.confirm(
      `确定要删除班级"${cls.name}"吗？删除后班级成员将无法继续访问。`,
      '删除确认',
      { type: 'warning' }
    )
    await deleteClassApi(cls.id)
    ElMessage.success('删除成功')
    fetchClasses()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '删除失败')
    }
  }
}

function copyCode(code) {
  navigator.clipboard.writeText(code)
  ElMessage.success('邀请码已复制')
}

function goToDetail(id) {
  router.push(`/teacher/class/${id}`)
}

onMounted(() => {
  fetchClasses()
})
</script>

<style scoped>
.class-management {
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
  color: #1e3a5f;
}

.class-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
}

.class-card {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  border: 1px solid #e5e7eb;
  transition: all 0.2s;
}

.class-card:hover {
  box-shadow: 0 4px 16px rgba(37, 99, 235, 0.1);
}

.class-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  cursor: pointer;
}

.class-icon {
  font-size: 32px;
}

.class-name {
  font-size: 16px;
  font-weight: 700;
  color: #1e3a5f;
}

.class-member-count {
  font-size: 13px;
  color: #6b7280;
}

.class-desc {
  color: #6b7280;
  font-size: 13px;
  margin-bottom: 16px;
  line-height: 1.5;
}

.class-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid #f3f4f6;
}

.invite-code {
  font-size: 13px;
  color: #6b7280;
  display: flex;
  align-items: center;
  gap: 4px;
}

.invite-code .code {
  font-family: monospace;
  font-weight: 600;
  color: #2563eb;
  background: #eff6ff;
  padding: 2px 6px;
  border-radius: 4px;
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
