<template>
  <el-card>
    <template #header>
      <div class="header-row">
        <div class="header-left">
          <span>知识点管理</span>
          <el-select v-model="selectedSubjectId" placeholder="请选择学科" style="width: 220px" @change="loadData">
            <el-option v-for="item in subjects" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </div>
        <el-button type="primary" :disabled="!selectedSubjectId" @click="openCreate">新增知识点</el-button>
      </div>
    </template>

    <el-empty v-if="!selectedSubjectId" description="请先选择学科" />

    <el-table v-else :data="list" border v-loading="loading">
      <el-table-column prop="name" label="知识点名称" />
      <el-table-column prop="description" label="说明">
        <template #default="scope">{{ scope.row.description || '-' }}</template>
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
          <el-popconfirm title="确定删除该知识点吗？" @confirm="deleteRow(scope.row)">
            <template #reference>
              <el-button link type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="visible" :title="form.id ? '编辑知识点' : '新增知识点'" width="560px">
    <el-form :model="form" label-width="90px">
      <el-form-item label="知识点名称">
        <el-input v-model="form.name" placeholder="请输入知识点名称" />
      </el-form-item>
      <el-form-item label="说明">
        <el-input v-model="form.description" type="textarea" :rows="3" placeholder="可选" />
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
import { listAdminSubjectsApi } from '@/api/subject'
import {
  listAdminKnowledgePointsApi,
  createKnowledgePointApi,
  updateKnowledgePointApi,
  deleteKnowledgePointApi
} from '@/api/knowledge-point'

const subjects = ref([])
const selectedSubjectId = ref(null)
const list = ref([])
const loading = ref(false)
const visible = ref(false)
const enabledSwitch = ref(true)
const emptyForm = () => ({ id: null, name: '', description: '', sortOrder: 0, enabled: 1 })
const form = reactive(emptyForm())

const loadSubjects = async () => {
  const res = await listAdminSubjectsApi()
  subjects.value = res.data || []
  if (!selectedSubjectId.value && subjects.value.length > 0) {
    selectedSubjectId.value = subjects.value[0].id
  }
}

const loadData = async () => {
  if (!selectedSubjectId.value) return
  loading.value = true
  try {
    const res = await listAdminKnowledgePointsApi(selectedSubjectId.value)
    list.value = res.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载知识点失败')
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
    ElMessage.warning('请输入知识点名称')
    return
  }
  try {
    const payload = {
      subjectId: selectedSubjectId.value,
      name: form.name.trim(),
      description: form.description?.trim() || '',
      sortOrder: form.sortOrder || 0,
      enabled: enabledSwitch.value ? 1 : 0
    }
    if (form.id) {
      await updateKnowledgePointApi(form.id, payload)
    } else {
      await createKnowledgePointApi(payload)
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
    await deleteKnowledgePointApi(row.id)
    ElMessage.success('删除成功')
    await loadData()
  } catch (error) {
    ElMessage.error(error.message || '删除失败')
  }
}

onMounted(async () => {
  await loadSubjects()
  await loadData()
})
</script>

<style scoped>
.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
