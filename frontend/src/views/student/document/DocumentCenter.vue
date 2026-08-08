<template>
  <div class="document-center">
    <el-card class="upload-card">
      <template #header>
        <span>文档上传</span>
      </template>
      <div class="upload-header">
        <div class="upload-copy">
          <div class="upload-title">把资料转成下一轮学习入口</div>
          <div class="upload-desc">上传文档、生成摘要后，可直接发起问答、生成练习或沉淀到学习总结。</div>
        </div>
        <el-select v-model="selectedSubjectId" clearable placeholder="关联学科（可选）" class="subject-select">
          <el-option v-for="item in subjects" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </div>
      <el-upload
        :before-upload="beforeUpload"
        :http-request="uploadFile"
        accept=".pdf,.txt"
        :show-file-list="false"
      >
        <el-button type="primary" :loading="uploading">上传 PDF / TXT 文档</el-button>
        <template #tip>
          <div class="el-upload__tip">支持 PDF 和 TXT 格式，文件大小不超过 20MB</div>
        </template>
      </el-upload>
    </el-card>

    <el-card class="doc-list-card" style="margin-top:16px">
      <template #header><span>我的文档</span></template>
      <el-table :data="documents" v-loading="loading" empty-text="暂无文档">
        <el-table-column prop="fileName" label="文件名" min-width="220" />
        <el-table-column label="学科" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.subjectName" size="small" type="success">{{ row.subjectName }}</el-tag>
            <span v-else class="muted-text">未关联</span>
          </template>
        </el-table-column>
        <el-table-column label="建议主题" min-width="180">
          <template #default="{ row }">{{ row.suggestedTopic || '文档重点' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="上传时间" width="180">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="摘要状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.hasSummary ? 'success' : 'info'">{{ row.hasSummary ? '已生成' : '未生成' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="summarize(row.id)" :loading="summarizingId === row.id">生成摘要</el-button>
            <el-button size="small" type="info" @click="viewSummary(row)" :disabled="!row.hasSummary">查看摘要</el-button>
            <el-button v-if="row.fileUrl" size="small" type="success" @click="downloadFile(row.fileUrl)">下载</el-button>
            <el-popconfirm title="确定删除该文档吗？删除后不可恢复。" @confirm="deleteDocument(row.id)">
              <template #reference>
                <el-button size="small" type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="summaryDialogVisible" title="文档摘要" width="760px">
      <div class="summary-dialog-content">
        <div class="summary-meta-tags">
          <el-tag v-if="activeDocument?.subjectName" type="success" effect="light">学科：{{ activeDocument.subjectName }}</el-tag>
          <el-tag v-if="activeDocument?.suggestedTopic" type="warning" effect="light">主题：{{ activeDocument.suggestedTopic }}</el-tag>
        </div>
        <p class="summary-text">{{ currentSummary }}</p>
        <div class="doc-qa-section" v-if="activeDocument?.hasSummary">
          <div class="doc-qa-title">💬 针对文档提问</div>
          <div class="doc-qa-input">
            <el-input v-model="docQaQuestion" placeholder="输入关于这篇文档的问题..." @keyup.enter="askAboutDocument">
              <template #append>
                <el-button :loading="docQaLoading" @click="askAboutDocument">提问</el-button>
              </template>
            </el-input>
          </div>
          <div v-if="docQaAnswer" class="doc-qa-answer">
            <div class="doc-qa-answer-label">AI 回答：</div>
            <div class="doc-qa-answer-text">{{ docQaAnswer }}</div>
          </div>
        </div>
        <div v-if="activeDocument?.hasSummary" class="doc-next-actions">
          <div class="doc-next-copy">
            <div class="doc-next-title">把这份资料继续学下去</div>
            <div class="doc-next-desc">基于当前文档摘要，直接进入问答深化、练习巩固或学习总结。</div>
          </div>
          <div class="doc-next-buttons">
            <el-button type="primary" plain @click="goToQaFromDocument(activeDocument)">去 AI 问答</el-button>
            <el-button plain @click="goToExerciseFromDocument(activeDocument)">去生成练习</el-button>
            <el-button plain @click="goToSummaryFromDocument(activeDocument)">去学习总结</el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../../../api/request'
import { listEnabledSubjectsApi } from '../../../api/subject'

const router = useRouter()
const documents = ref([])
const subjects = ref([])
const selectedSubjectId = ref(null)
const loading = ref(false)
const uploading = ref(false)
const summarizingId = ref(null)
const summaryDialogVisible = ref(false)
const currentSummary = ref('')
const activeDocument = ref(null)
const docQaQuestion = ref('')
const docQaAnswer = ref('')
const docQaLoading = ref(false)

const currentTopic = computed(() => activeDocument.value?.suggestedTopic || '文档重点')
const currentQaPrompt = computed(() => {
  if (!activeDocument.value) {
    return '请根据这份学习资料帮我梳理重点，并给出下一步学习建议。'
  }
  const title = activeDocument.value.fileName || '这份学习资料'
  return `我刚学习了《${title}》的摘要，请围绕“${currentTopic.value}”帮我梳理核心知识点、易错点和下一步建议。`
})

async function loadSubjects() {
  try {
    const res = await listEnabledSubjectsApi()
    subjects.value = res.data || []
  } catch (e) {
    ElMessage.error(e?.message || '加载学科失败')
  }
}

async function loadDocuments() {
  loading.value = true
  try {
    const res = await request.get('/student/documents')
    documents.value = res.data || []
  } catch (e) {
    ElMessage.error('加载文档列表失败')
  } finally {
    loading.value = false
  }
}

function beforeUpload(file) {
  const ext = file.name.split('.').pop().toLowerCase()
  if (!['pdf', 'txt'].includes(ext)) {
    ElMessage.error('仅支持 PDF 和 TXT 文件')
    return false
  }
  if (file.size > 20 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 20MB')
    return false
  }
  return true
}

async function uploadFile({ file }) {
  uploading.value = true
  const formData = new FormData()
  formData.append('file', file)
  if (selectedSubjectId.value) {
    formData.append('subjectId', String(selectedSubjectId.value))
  }
  try {
    await request.post('/student/documents/upload', formData)
    ElMessage.success('上传成功')
    await loadDocuments()
  } catch (e) {
    ElMessage.error(e?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

async function summarize(id) {
  summarizingId.value = id
  try {
    const res = await request.post(`/student/documents/${id}/summarize`)
    ElMessage.success('摘要生成成功')
    const doc = res.data
    const index = documents.value.findIndex(item => item.id === id)
    if (index >= 0) {
      documents.value[index] = doc
      documents.value = [...documents.value]
    }
    viewSummary(doc)
    await loadDocuments()
  } catch (e) {
    ElMessage.error(e?.message || '摘要生成失败')
  } finally {
    summarizingId.value = null
  }
}

async function askAboutDocument() {
  if (!docQaQuestion.value.trim() || !activeDocument.value) return
  docQaLoading.value = true
  docQaAnswer.value = ''
  try {
    const res = await request.post(`/student/documents/${activeDocument.value.id}/ask`, { question: docQaQuestion.value })
    docQaAnswer.value = res.data
  } catch (e) {
    ElMessage.error('问答失败，请稍后重试')
  } finally {
    docQaLoading.value = false
  }
}

function viewSummary(row) {
  activeDocument.value = row
  currentSummary.value = row.summary || '暂无摘要'
  summaryDialogVisible.value = true
  docQaQuestion.value = ''
  docQaAnswer.value = ''
}

function buildDocumentQuery(row) {
  const query = { source: 'document' }
  if (row?.subjectId) {
    query.subjectId = String(row.subjectId)
  }
  if (row?.suggestedTopic) {
    query.topic = row.suggestedTopic
  }
  return query
}

function goToQaFromDocument(row) {
  const query = buildDocumentQuery(row)
  query.query = currentQaPrompt.value
  summaryDialogVisible.value = false
  router.push({ path: '/student/qa', query })
}

function goToExerciseFromDocument(row) {
  const query = buildDocumentQuery(row)
  summaryDialogVisible.value = false
  router.push({ path: '/student/exercise', query })
}

function goToSummaryFromDocument(row) {
  const query = buildDocumentQuery(row)
  summaryDialogVisible.value = false
  router.push({ path: '/student/summary', query })
}

function downloadFile(fileUrl) {
  window.open(fileUrl, '_blank')
}

async function deleteDocument(id) {
  try {
    await request.delete(`/student/documents/${id}`)
    ElMessage.success('删除成功')
    documents.value = documents.value.filter(item => item.id !== id)
  } catch (e) {
    ElMessage.error(e?.message || '删除失败')
  }
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleString('zh-CN')
}

onMounted(async () => {
  await Promise.all([loadSubjects(), loadDocuments()])
})
</script>

<style scoped>
.document-center {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.upload-card,
.doc-list-card {
  border-radius: 16px;
}

.upload-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.upload-copy {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.upload-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.upload-desc {
  font-size: 13px;
  line-height: 1.7;
  color: #606266;
}

.subject-select {
  width: 240px;
  flex-shrink: 0;
}

.muted-text {
  color: #909399;
}

.summary-dialog-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.summary-meta-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.summary-text {
  margin: 0;
  white-space: pre-wrap;
  line-height: 1.8;
  color: #303133;
}

.doc-next-actions {
  border: 1px solid #dbeafe;
  border-radius: 14px;
  background: linear-gradient(135deg, #f8fbff, #f5f3ff);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.doc-next-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.doc-next-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.doc-next-desc {
  font-size: 13px;
  line-height: 1.7;
  color: #606266;
}

.doc-next-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.doc-qa-section {
  border: 1px solid #e4e7ed;
  border-radius: 14px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: #fafbfc;
}

.doc-qa-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.doc-qa-input {
  display: flex;
  gap: 8px;
}

.doc-qa-answer {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  padding: 12px 16px;
}

.doc-qa-answer-label {
  font-size: 13px;
  font-weight: 600;
  color: #409eff;
  margin-bottom: 6px;
}

.doc-qa-answer-text {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
}

@media (max-width: 960px) {
  .upload-header {
    flex-direction: column;
  }

  .subject-select {
    width: 100%;
  }
}
</style>
