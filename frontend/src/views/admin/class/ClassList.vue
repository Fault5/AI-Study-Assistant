<template>
  <el-card>
    <template #header>
      <div style="display: flex; align-items: center; justify-content: space-between;">
        <span>班级管理</span>
        <el-input v-model="searchName" placeholder="搜索班级名称" style="width: 200px;" clearable @keyup.enter="loadClasses" />
      </div>
    </template>

    <el-table :data="filteredClasses" border v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="班级名称" />
      <el-table-column prop="description" label="描述" show-overflow-tooltip />
      <el-table-column prop="creatorName" label="创建者" width="120" />
      <el-table-column prop="memberCount" label="成员数" width="100" />
      <el-table-column prop="inviteCode" label="邀请码" width="120">
        <template #default="{ row }">
          <span class="invite-code">{{ row.inviteCode }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listAllClassesApi, adminDeleteClassApi } from '@/api/admin'

const classes = ref([])
const loading = ref(false)
const searchName = ref('')

const filteredClasses = computed(() => {
  if (!searchName.value) return classes.value
  return classes.value.filter(c => c.name.includes(searchName.value))
})

const loadClasses = async () => {
  try {
    loading.value = true
    const res = await listAllClassesApi()
    classes.value = res.data || []
  } catch (e) {
    ElMessage.error(e.message || '加载失败')
  } finally {
    loading.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除班级 "${row.name}" 吗？该操作不可恢复。`, '删除确认', { type: 'warning' })
    await adminDeleteClassApi(row.id)
    ElMessage.success('删除成功')
    loadClasses()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

onMounted(loadClasses)
</script>

<style scoped>
.invite-code {
  font-family: monospace;
  font-weight: 600;
  color: #2563eb;
  background: #eff6ff;
  padding: 2px 6px;
  border-radius: 4px;
}
</style>
