<template>
  <el-card>
    <template #header>
      <div class="header-row">
        <span>AI 配置管理</span>
        <el-button type="primary" @click="openCreate">新增配置</el-button>
      </div>
    </template>

    <el-table :data="list" border>
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="provider" label="供应商" />
      <el-table-column prop="modelName" label="模型" />
      <el-table-column label="Embedding">
        <template #default="scope">
          <span v-if="scope.row.embeddingModel">{{ scope.row.embeddingModel }}</span>
          <el-tag v-else type="info" size="small">未配置</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="baseUrl" label="Base URL" />
      <el-table-column prop="enabled" label="状态">
        <template #default="scope">
          <el-tag :type="scope.row.enabled === 1 ? 'success' : 'info'">
            {{ scope.row.enabled === 1 ? '启用中' : '未启用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="scope">
          <el-button link type="primary" @click="editRow(scope.row)">编辑</el-button>
          <el-button link type="success" @click="enableRow(scope.row)">启用</el-button>
          <el-button link @click="testRow(scope.row)">测试</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="visible" title="AI配置" width="640px">
    <el-form :model="form" label-width="100px">
      <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="供应商"><el-input v-model="form.provider" /></el-form-item>
      <el-form-item label="Base URL"><el-input v-model="form.baseUrl" placeholder="如 https://api.openai.com/v1" /></el-form-item>
      <el-form-item label="API Key"><el-input v-model="form.apiKey" type="password" show-password /></el-form-item>
      <el-form-item label="模型名"><el-input v-model="form.modelName" placeholder="如 gpt-4o-mini / deepseek-chat / qwen-max" /></el-form-item>
      <el-form-item label="Embedding模型">
        <el-input v-model="form.embeddingModel" placeholder="可选，用于文档检索（RAG），如 embedding-3" />
      </el-form-item>
      <el-form-item label="Embedding Base URL">
        <el-input v-model="form.embeddingBaseUrl" placeholder="可选，embedding 供应商与聊天不同时才需填写，如 https://open.bigmodel.cn/api/paas/v4" />
      </el-form-item>
      <el-form-item label="Embedding API Key">
        <el-input v-model="form.embeddingApiKey" type="password" show-password placeholder="可选，为空则复用上方 API Key" />
      </el-form-item>
      <el-form-item label="温度"><el-input-number v-model="form.temperature" :min="0" :max="2" :step="0.1" /></el-form-item>
      <el-form-item label="最大Token"><el-input-number v-model="form.maxTokens" :min="1" :max="8192" /></el-form-item>
      <el-form-item label="启用"><el-switch v-model="enabledSwitch" /></el-form-item>
      <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button @click="testCurrent">测试当前表单</el-button>
      <el-button type="primary" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { enableAiConfigApi, listAiConfigsApi, saveAiConfigApi, testAiConfigApi, testAiConfigPayloadApi } from '../../../api/admin'

const list = ref([])
const visible = ref(false)
const enabledSwitch = ref(false)
const emptyForm = () => ({ id: null, name: '', provider: '', baseUrl: '', apiKey: '', modelName: '', embeddingModel: '', embeddingBaseUrl: '', embeddingApiKey: '', temperature: 0.7, maxTokens: 2048, enabled: 0, remark: '' })
const form = reactive(emptyForm())

const loadData = async () => {
  const res = await listAiConfigsApi()
  list.value = res.data || []
}

const openCreate = () => {
  Object.assign(form, emptyForm())
  enabledSwitch.value = false
  visible.value = true
}

const editRow = (row) => {
  Object.assign(form, row)
  enabledSwitch.value = row.enabled === 1
  visible.value = true
}

const save = async () => {
  try {
    form.enabled = enabledSwitch.value ? 1 : 0
    await saveAiConfigApi(form)
    ElMessage.success('保存成功')
    visible.value = false
    await loadData()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  }
}

const enableRow = async (row) => {
  try {
    await enableAiConfigApi(row.id)
    ElMessage.success('启用成功')
    await loadData()
  } catch (error) {
    ElMessage.error(error.message || '启用失败')
  }
}

const testRow = async (row) => {
  try {
    const res = await testAiConfigApi(row.id)
    ElMessage.success(res.data)
  } catch (error) {
    ElMessage.error(error.message || '测试失败')
  }
}

const testCurrent = async () => {
  try {
    const payload = {
      name: form.name,
      provider: form.provider,
      baseUrl: form.baseUrl,
      apiKey: form.apiKey,
      modelName: form.modelName,
      temperature: form.temperature,
      maxTokens: form.maxTokens
    }
    const res = await testAiConfigPayloadApi(payload)
    ElMessage.success(res.data)
  } catch (error) {
    ElMessage.error(error.message || '测试失败')
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-row { display: flex; align-items: center; justify-content: space-between; }
</style>
