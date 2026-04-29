<template>
  <el-card>
    <template #header>
      <div class="header-row">
        <span>学科管理</span>
        <el-button type="primary" @click="openCreate">新增学科</el-button>
      </div>
    </template>

    <el-table :data="list" border v-loading="loading">
      <el-table-column prop="name" label="学科名称" />
      <el-table-column prop="description" label="说明">
        <template #default="scope">
          {{ scope.row.description || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="100" />
      <el-table-column prop="enabled" label="状态" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.enabled === 1 ? 'success' : 'info'">
            {{ scope.row.enabled === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="scope">
          <el-button link type="primary" @click="editRow(scope.row)">编辑</el-button>
          <el-popconfirm title="确定删除该学科吗？" @confirm="deleteRow(scope.row)">
            <template #reference>
              <el-button link type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="visible" :title="form.id ? '编辑学科' : '新增学科'" width="560px">
    <el-form :model="form" label-width="80px">
      <el-form-item label="学科名称">
        <el-input v-model="form.name" placeholder="请输入学科名称" />
      </el-form-item>
      <el-form-item label="说明">
        <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入学科说明（可选）" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
      </el-form-item>
      <el-form-item label="启用状态">
        <el-switch v-model="enabledSwitch" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listAdminSubjectsApi, createSubjectApi, updateSubjectApi, deleteSubjectApi } from '../../../api/subject'

const list = ref([])
const loading = ref(false)
const visible = ref(false)
const enabledSwitch = ref(true)
const emptyForm = () => ({ id: null, name: '', description: '', sortOrder: 0, enabled: 1 })
const form = reactive(emptyForm())

const loadData = async () => {
  loading.value = true
  try {
    const res = await listAdminSubjectsApi()
    list.value = res.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载学科失败')
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  Object.assign(form, emptyForm())
  enabledSwitch.value = true
  visible.value = true
}

const editRow = (row) => {
  Object.assign(form, row)
  enabledSwitch.value = row.enabled === 1
  visible.value = true
}

const save = async () => {
  if (!form.name?.trim()) {
    ElMessage.warning('请输入学科名称')
    return
  }
  try {
    const payload = {
      name: form.name.trim(),
      description: form.description?.trim() || '',
      sortOrder: form.sortOrder || 0,
      enabled: enabledSwitch.value ? 1 : 0
    }
    if (form.id) {
      await updateSubjectApi(form.id, payload)
    } else {
      await createSubjectApi(payload)
    }
    ElMessage.success('保存成功')
    visible.value = false
    await loadData()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  }
}

const deleteRow = async (row) => {
  try {
    await deleteSubjectApi(row.id)
    ElMessage.success('删除成功')
    await loadData()
  } catch (error) {
    ElMessage.error(error.message || '删除失败')
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
