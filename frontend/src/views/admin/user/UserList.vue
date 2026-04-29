<template>
  <el-card>
    <template #header>
      <div style="display: flex; align-items: center; justify-content: space-between;">
        <span>用户管理</span>
        <div style="display: flex; gap: 12px; align-items: center;">
          <el-input v-model="searchUsername" placeholder="搜索用户名" style="width: 200px;" clearable @keyup.enter="loadUsers" />
          <el-button type="primary" @click="showCreateDialog = true">添加用户</el-button>
        </div>
      </div>
    </template>

    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="nickname" label="昵称" />
      <el-table-column prop="roleCode" label="角色" width="150">
        <template #default="{ row }">
          <el-select v-model="row.roleCode" size="small" style="width: 120px;" @change="handleRoleChange(row)">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="老师" value="TEACHER" />
            <el-option label="学生" value="USER" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="180">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button
            size="small"
            :type="row.status === 1 ? 'warning' : 'success'"
            @click="toggleStatus(row)"
          >{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
          <el-button size="small" type="danger" @click="resetPassword(row)">重置密码</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      style="margin-top: 16px; justify-content: flex-end; display: flex;"
      v-model:current-page="page"
      v-model:page-size="pageSize"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      :total="total"
      @size-change="loadUsers"
      @current-change="loadUsers"
    />

    <!-- 创建用户对话框 -->
    <el-dialog v-model="showCreateDialog" title="添加用户" width="420px">
      <el-form :model="createForm" :rules="createRules" ref="createFormRef" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="createForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="createForm.nickname" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="createForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="createForm.email" placeholder="请输入邮箱（选填）" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCode">
          <el-select v-model="createForm.roleCode" style="width: 100%;">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="老师" value="TEACHER" />
            <el-option label="学生" value="USER" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreate" :loading="creating">创建</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listUsersApi, createUserApi, updateUserStatusApi, updateUserRoleApi, resetUserPasswordApi } from '../../../api/admin'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const searchUsername = ref('')
const showCreateDialog = ref(false)
const creating = ref(false)
const createFormRef = ref()

const createForm = ref({
  username: '',
  nickname: '',
  password: '',
  email: '',
  roleCode: 'USER'
})

const createRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, message: '密码至少6位', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const loadUsers = async () => {
  try {
    loading.value = true
    const res = await listUsersApi({ page: page.value, size: pageSize.value, username: searchUsername.value || undefined })
    rows.value = res.data.records
    total.value = res.data.total
  } catch (e) {
    ElMessage.error(e.message || '加载失败')
  } finally {
    loading.value = false
  }
}

const handleCreate = async () => {
  try {
    await createFormRef.value.validate()
    creating.value = true
    await createUserApi(createForm.value)
    ElMessage.success('用户创建成功')
    showCreateDialog.value = false
    createForm.value = { username: '', nickname: '', password: '', email: '', roleCode: 'USER' }
    loadUsers()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '创建失败')
  } finally {
    creating.value = false
  }
}

const handleRoleChange = async (row) => {
  try {
    await updateUserRoleApi(row.id, row.roleCode)
    ElMessage.success('角色已更新')
  } catch (e) {
    ElMessage.error(e.message || '更新失败')
    loadUsers()
  }
}

const toggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 0 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定要${action}用户 "${row.username}" 吗？`, '提示', { type: 'warning' })
    await updateUserStatusApi(row.id, newStatus)
    ElMessage.success(`${action}成功`)
    loadUsers()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || `${action}失败`)
  }
}

const resetPassword = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt(
      `请输入用户 "${row.username}" 的新密码`,
      '重置密码',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputType: 'password',
        inputPlaceholder: '请输入 6-20 位新密码',
        inputValidator: (value) => {
          if (!value || !value.trim()) return '请输入新密码'
          if (value.length < 6 || value.length > 20) return '新密码长度需为6-20位'
          return true
        },
        type: 'warning'
      }
    )
    const res = await resetUserPasswordApi(row.id, value)
    ElMessage.success(res.message || '密码重置成功')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '重置失败')
  }
}

const formatTime = (time) => {
  if (!time) return '-'
  return time.replace('T', ' ').slice(0, 19)
}

onMounted(loadUsers)
</script>
