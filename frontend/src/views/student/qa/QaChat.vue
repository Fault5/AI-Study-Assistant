<template>
  <div class="qa-chat-page">
    <el-card class="session-card">
      <template #header>
        <div class="panel-header">
          <span>最近会话</span>
          <div class="panel-header-actions">
            <el-button size="small" :type="manageMode ? 'warning' : 'default'" @click="toggleManageMode">
              {{ manageMode ? '取消' : '管理' }}
            </el-button>
            <el-button type="primary" size="small" @click="createSession" :disabled="manageMode">新建对话</el-button>
          </div>
        </div>
        <el-input v-model="keyword" placeholder="搜索会话..." @input="debounceSearch" clearable style="margin-top: 8px;" />
      </template>
      <el-empty v-if="sessions.length === 0" description="暂无会话" />
      <div v-else class="session-list">
        <div
          v-for="item in sessions"
          :key="item.id"
          class="session-item"
          :class="{ active: item.id === activeSessionId && !manageMode }"
        >
          <el-checkbox
            v-if="manageMode"
            :model-value="selectedSessions.includes(item.id)"
            @change="toggleSessionSelection(item.id)"
            @click.stop
            class="session-checkbox"
          />
          <div class="session-content" @click="manageMode ? toggleSessionSelection(item.id) : openSession(item.id)">
            <template v-if="renamingSessionId === item.id">
              <el-input
                v-model="renameTitle"
                size="small"
                @keyup.enter="confirmRename(item.id)"
                @keyup.escape="cancelRename"
                @blur="confirmRename(item.id)"
                @click.stop
                ref="renameInputRef"
              />
            </template>
            <template v-else>
              <div class="session-title">{{ item.title || '新对话' }}</div>
            </template>
            <div class="session-meta">
              <span>{{ item.subjectName || '未识别学科' }}</span>
              <span>{{ formatTime(item.lastMessageAt || item.createTime) }}</span>
            </div>
          </div>
          <div v-if="!manageMode" class="session-actions">
            <el-button link type="primary" size="small" class="rename-btn" @click.stop="startRename(item)" title="重命名">编辑</el-button>
            <el-popconfirm title="确定删除该会话吗？" @confirm="deleteSession(item.id)">
              <template #reference>
                <el-button link type="danger" size="small" class="delete-btn">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </div>
        <div v-if="manageMode && selectedSessions.length > 0" class="batch-delete-bar">
          <span class="batch-count">已选 {{ selectedSessions.length }} 个会话</span>
          <el-popconfirm title="确定批量删除选中的会话吗？" @confirm="batchDeleteSessions">
            <template #reference>
              <el-button type="danger" size="small">批量删除</el-button>
            </template>
          </el-popconfirm>
        </div>
      </div>
    </el-card>

    <el-card class="chat-card">
      <template #header>
        <div class="panel-header">
          <div>
            <div class="chat-title">AI 智能问答</div>
            <div class="chat-subject-row">
              <el-tag size="small" type="info">{{ currentSubjectLabel }}</el-tag>
              <el-tag v-if="activeSession?.subjectSource === 'MANUAL'" size="small" type="success">手动选择</el-tag>
              <el-tag v-else-if="activeSession?.subjectSource === 'INFERRED'" size="small" type="warning">AI识别</el-tag>
              <el-tag v-else size="small">待识别</el-tag>
            </div>
            <div class="chat-next-actions">
              <div class="next-actions-text">
                <div class="next-actions-title">继续这轮学习</div>
                <div class="next-actions-desc">把当前问答直接转成练习、错题复习或阶段总结。</div>
              </div>
              <div class="next-actions-buttons">
                <el-button type="primary" plain @click="goToExerciseFromQa">去生成练习</el-button>
                <el-button plain @click="goToWrongBookFromQa">去错题本</el-button>
                <el-button plain @click="goToSummaryFromQa">去学习总结</el-button>
              </div>
            </div>
          </div>
          <div class="chat-tools">
            <el-input v-model="messageKeyword" size="small" placeholder="会话内检索" clearable class="search-input" />
            <el-button size="small" :disabled="!activeSessionId" @click="handleExport('md')">导出MD</el-button>
            <el-button size="small" :disabled="!activeSessionId" @click="handleExport('txt')">导出TXT</el-button>
          </div>
        </div>
      </template>

      <div class="message-list" ref="messageListRef" v-loading="loadingMessages" @scroll="handleMessageListScroll">
        <el-empty v-if="displayedMessages.length === 0 && !isStreaming" description="开始你的第一轮提问吧" />
        <div v-else>
          <div
            v-for="item in displayedMessages"
            :key="item.id"
            class="message-row"
            :class="item.role === 'user' ? 'user-row' : 'assistant-row'"
          >
            <div class="message-bubble" :class="item.role === 'user' ? 'user-bubble' : 'assistant-bubble'">
              <div class="message-role">{{ item.role === 'user' ? '我' : 'AI 助手' }}</div>
              <div class="message-content" :class="{ 'markdown-body': item.role === 'assistant' && !item.failed && !item.stopped }">
                <span v-if="item.failed" class="failed-indicator">生成失败</span>
                <span v-else-if="item.stopped" class="stopped-indicator">已停止</span>
                <div
                  v-if="item.role === 'assistant' && !item.failed && !item.stopped"
                  v-html="renderMarkdown(item.content)"
                />
                <span v-else class="message-text">{{ item.content }}</span>
              </div>
              <div v-if="item.role === 'assistant' && !item.failed && !item.stopped" class="message-actions">
                <button class="copy-btn" @click="copyMessage(item.content)" title="复制">
                  📋
                </button>
              </div>
              <div class="message-footer">
                <span>{{ item.subjectName || '未识别学科' }}</span>
                <span>{{ formatTime(item.createTime) }}</span>
              </div>
            </div>
          </div>
          <div v-if="isStreaming" class="message-row assistant-row">
            <div class="message-bubble assistant-bubble">
              <div class="message-role">AI 助手</div>
              <div class="message-content">
                <span class="streaming-indicator">正在生成...</span>
                <span class="message-text">{{ streamingText }}</span>
              </div>
              <div class="message-footer">
                <span>{{ streamingSubjectName || '未识别学科' }}</span>
                <span>刚刚</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="composer">
        <el-select v-model="selectedSubjectId" clearable placeholder="手动选择学科（可选）" class="subject-select">
          <el-option v-for="item in subjects" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-input
          v-model="inputMessage"
          type="textarea"
          :rows="4"
          resize="none"
          placeholder="请输入你的学习问题，支持连续追问（Enter发送，Shift+Enter换行）"
          @keydown.enter="handleEnterKey"
        />
        <div class="composer-actions">
          <span class="composer-tip">Enter 发送 / Shift+Enter 换行</span>
          <div class="composer-buttons">
            <el-button v-if="submitting" type="danger" plain @click="abortStreaming(true)">停止生成</el-button>
            <el-button v-else type="primary" @click="sendMessage">发送</el-button>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, onBeforeUnmount, shallowRef } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { createQaSessionApi, listQaMessagesApi, listQaSessionsApi, streamQaMessageApi, deleteQaSessionApi, deleteQaSessionsApi, exportQaSessionApi, renameQaSessionApi } from '../../../api/qa'
import { listEnabledSubjectsApi } from '../../../api/subject'
import { startStudySessionApi, endStudySessionApi } from '../../../api/studyrecord'

const router = useRouter()
const route = useRoute()
const sessions = ref([])
const messages = shallowRef([])
const subjects = ref([])
const activeSessionId = ref(null)
const selectedSubjectId = ref(null)
const inputMessage = ref('')
const loadingMessages = ref(false)
const submitting = ref(false)
const streamingController = ref(null)
const streamingSessionId = ref(null)
const streamingText = ref('')
const streamingSubjectName = ref('')
const isStreaming = ref(false)
const keyword = ref('')
const messageKeyword = ref('')
const renamingSessionId = ref(null)
const renameTitle = ref('')
const manageMode = ref(false)
const selectedSessions = ref([])
const messageListRef = ref(null)
let searchTimer = null
let scrollFrameId = null
let streamRenderFrameId = null
let streamFlushTimer = null
let streamingContent = ''
const studySessionId = ref(null)
const pendingExerciseReviewContext = ref(null)
const autoScrollEnabled = ref(true)
const EXERCISE_REVIEW_CONTEXT_KEY = 'qa.exerciseReviewContext'
const AUTO_SCROLL_THRESHOLD = 80
const STREAM_FLUSH_INTERVAL = 32
const MAX_CACHE_SIZE = 200
const markdownCache = new Map()

marked.setOptions({
  gfm: true,
  breaks: true
})

const activeSession = computed(() => sessions.value.find(item => item.id === activeSessionId.value) || null)
const currentSubjectLabel = computed(() => activeSession.value?.subjectName || '当前学科：未识别')
const activeSubjectId = computed(() => activeSession.value?.subjectId || selectedSubjectId.value || null)
const latestUserQuestion = computed(() => {
  for (let index = messages.value.length - 1; index >= 0; index -= 1) {
    const item = messages.value[index]
    if (item.role === 'user' && item.content?.trim()) {
      return item.content.trim()
    }
  }
  return inputMessage.value.trim()
})
const latestTopic = computed(() => {
  const question = latestUserQuestion.value
  if (!question) return ''
  return question.length > 40 ? `${question.slice(0, 40)}...` : question
})
const displayedMessages = computed(() => {
  if (!messageKeyword.value) {
    return messages.value
  }
  const keywordText = messageKeyword.value.toLowerCase()
  return messages.value.filter(item => (item.content || '').toLowerCase().includes(keywordText))
})

const copyMessage = async (content) => {
  try {
    await navigator.clipboard.writeText(content)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败')
  }
}

const renderMarkdown = (content) => {
  const source = content || ''
  if (markdownCache.has(source)) {
    return markdownCache.get(source)
  }
  const html = DOMPurify.sanitize(marked.parse(source))
  if (markdownCache.size >= MAX_CACHE_SIZE) {
    const oldestKey = markdownCache.keys().next().value
    markdownCache.delete(oldestKey)
  }
  markdownCache.set(source, html)
  return html
}

const isNearBottom = () => {
  const list = messageListRef.value
  if (!list) {
    return true
  }
  return list.scrollHeight - list.scrollTop - list.clientHeight <= AUTO_SCROLL_THRESHOLD
}

const handleMessageListScroll = () => {
  autoScrollEnabled.value = isNearBottom()
}

const formatTime = (value) => {
  if (!value) return '刚刚'
  return String(value).replace('T', ' ').slice(0, 16)
}

const syncSession = (session) => {
  const index = sessions.value.findIndex(item => item.id === session.id)
  if (index >= 0) {
    sessions.value[index] = session
  } else {
    sessions.value.unshift(session)
  }
  sessions.value = [...sessions.value].sort((a, b) => String(b.lastMessageAt || b.createTime || '').localeCompare(String(a.lastMessageAt || a.createTime || '')))
}

const scrollToBottom = (force = false) => {
  if (!force && !autoScrollEnabled.value) {
    return
  }
  nextTick(() => {
    if (scrollFrameId) {
      cancelAnimationFrame(scrollFrameId)
    }
    scrollFrameId = requestAnimationFrame(() => {
      const list = messageListRef.value
      if (list) {
        list.scrollTop = list.scrollHeight
        autoScrollEnabled.value = true
      }
      scrollFrameId = null
    })
  })
}

const commitStreamingContent = (forceScroll = false) => {
  if (isStreaming.value) {
    streamingText.value = streamingContent
  }
  scrollToBottom(forceScroll)
}

const cancelPendingStreamFlush = () => {
  if (streamFlushTimer) {
    clearTimeout(streamFlushTimer)
    streamFlushTimer = null
  }
  if (streamRenderFrameId) {
    cancelAnimationFrame(streamRenderFrameId)
    streamRenderFrameId = null
  }
}

const flushStreamingMessage = () => {
  if (streamFlushTimer || streamRenderFrameId) {
    return
  }
  streamFlushTimer = setTimeout(() => {
    streamFlushTimer = null
    streamRenderFrameId = requestAnimationFrame(() => {
      commitStreamingContent()
      streamRenderFrameId = null
    })
  }, STREAM_FLUSH_INTERVAL)
}

const abortStreaming = (showMessage = false) => {
  if (streamingController.value) {
    streamingController.value.abort()
    streamingController.value = null
    streamingSessionId.value = null
    if (showMessage) {
      ElMessage.info('已中断当前生成')
    }
  }
}

const handleEnterKey = (event) => {
  if (event.shiftKey) {
    return
  }
  event.preventDefault()
  sendMessage()
}

const handleExport = async (format) => {
  if (!activeSessionId.value) {
    ElMessage.warning('请先选择会话')
    return
  }
  try {
    const blob = await exportQaSessionApi(activeSessionId.value, format)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `qa-session-${activeSessionId.value}.${format === 'txt' ? 'txt' : 'md'}`
    link.click()
    URL.revokeObjectURL(url)
  } catch (error) {
    ElMessage.error(error.message || '导出失败')
  }
}

const buildQaContextQuery = () => {
  const query = {}
  if (activeSubjectId.value) {
    query.subjectId = String(activeSubjectId.value)
  }
  if (latestTopic.value) {
    query.topic = latestTopic.value
  }
  if (latestUserQuestion.value) {
    query.query = latestUserQuestion.value
  }
  return query
}

const goToExerciseFromQa = () => {
  if (!activeSubjectId.value) {
    ElMessage.warning('先选择学科或完成一次识别后的提问，再去生成练习')
    return
  }
  router.push({ path: '/student/exercise', query: buildQaContextQuery() })
}

const goToWrongBookFromQa = () => {
  const query = activeSubjectId.value ? { subjectId: String(activeSubjectId.value) } : {}
  router.push({ path: '/student/wrong', query })
}

const goToSummaryFromQa = () => {
  const query = activeSubjectId.value ? { subjectId: String(activeSubjectId.value) } : {}
  router.push({ path: '/student/summary', query })
}

const deleteSession = async (sessionId) => {
  try {
    await deleteQaSessionApi(sessionId)
    sessions.value = sessions.value.filter(item => item.id !== sessionId)
    if (activeSessionId.value === sessionId) {
      if (sessions.value.length > 0) {
        await openSession(sessions.value[0].id)
      } else {
        await createSession()
      }
    }
    ElMessage.success('删除成功')
  } catch (error) {
    ElMessage.error(error.message || '删除失败')
  }
}

const startRename = (session) => {
  renamingSessionId.value = session.id
  renameTitle.value = session.title || ''
}

const cancelRename = () => {
  renamingSessionId.value = null
  renameTitle.value = ''
}

const confirmRename = async (sessionId) => {
  const title = renameTitle.value.trim()
  if (!title) {
    ElMessage.warning('标题不能为空')
    return
  }
  try {
    await renameQaSessionApi(sessionId, title)
    const session = sessions.value.find(item => item.id === sessionId)
    if (session) {
      session.title = title
    }
    ElMessage.success('重命名成功')
  } catch (error) {
    ElMessage.error(error.message || '重命名失败')
  } finally {
    cancelRename()
  }
}

const toggleManageMode = () => {
  manageMode.value = !manageMode.value
  if (!manageMode.value) {
    selectedSessions.value = []
  }
}

const toggleSessionSelection = (sessionId) => {
  const index = selectedSessions.value.indexOf(sessionId)
  if (index >= 0) {
    selectedSessions.value.splice(index, 1)
  } else {
    selectedSessions.value.push(sessionId)
  }
}

const batchDeleteSessions = async () => {
  if (selectedSessions.value.length === 0) return
  try {
    await deleteQaSessionsApi(selectedSessions.value)
    sessions.value = sessions.value.filter(item => !selectedSessions.value.includes(item.id))
    if (selectedSessions.value.includes(activeSessionId.value)) {
      if (sessions.value.length > 0) {
        await openSession(sessions.value[0].id)
      } else {
        await createSession()
      }
    }
    ElMessage.success('批量删除成功')
    selectedSessions.value = []
    manageMode.value = false
  } catch (error) {
    ElMessage.error(error.message || '批量删除失败')
  }
}

const loadSubjects = async () => {
  const res = await listEnabledSubjectsApi()
  subjects.value = res.data || []
}

const debounceSearch = () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(async () => {
    try {
      const res = await listQaSessionsApi({ keyword: keyword.value || undefined })
      sessions.value = res.data || []
    } catch (error) {
      ElMessage.error(error.message || '搜索失败')
    }
  }, 300)
}

const loadSessions = async () => {
  const res = await listQaSessionsApi({ keyword: keyword.value || undefined })
  sessions.value = res.data || []
  if (sessions.value.length > 0) {
    await openSession(sessions.value[0].id)
    return
  }
  await createSession(true)
}

const openSession = async (sessionId) => {
  if (submitting.value && streamingSessionId.value && streamingSessionId.value !== sessionId) {
    abortStreaming(true)
  }
  activeSessionId.value = sessionId
  loadingMessages.value = true
  try {
    const res = await listQaMessagesApi(sessionId)
    messages.value = [...(res.data || [])]
    autoScrollEnabled.value = true
    selectedSubjectId.value = activeSession.value?.subjectId || null
    scrollToBottom(true)
  } catch (error) {
    ElMessage.error(error.message || '加载消息失败')
  } finally {
    loadingMessages.value = false
  }
}

const createSession = async (preserveInput = false) => {
  try {
    selectedSubjectId.value = null
    if (!preserveInput) {
      inputMessage.value = ''
    }
    const res = await createQaSessionApi({})
    syncSession(res.data)
    await openSession(res.data.id)
  } catch (error) {
    ElMessage.error(error.message || '创建会话失败')
  }
}

const clearPendingExerciseReviewContext = () => {
  pendingExerciseReviewContext.value = null
  sessionStorage.removeItem(EXERCISE_REVIEW_CONTEXT_KEY)
}

const loadPendingExerciseReviewContext = () => {
  const raw = sessionStorage.getItem(EXERCISE_REVIEW_CONTEXT_KEY)
  if (!raw) {
    pendingExerciseReviewContext.value = null
    return
  }
  try {
    pendingExerciseReviewContext.value = JSON.parse(raw)
  } catch {
    clearPendingExerciseReviewContext()
  }
}

const sendMessage = async () => {
  const content = inputMessage.value.trim()
  if (!content) {
    ElMessage.warning('请输入消息内容')
    return
  }
  if (!activeSessionId.value) {
    ElMessage.warning('请先创建会话')
    return
  }
  if (submitting.value) {
    return
  }

  const exerciseReviewContext = pendingExerciseReviewContext.value
  const now = new Date().toISOString()
  const userMsgId = `user-${Date.now()}`
  const assistantMsgId = `assistant-${Date.now()}`
  const assistantSubjectSource = selectedSubjectId.value ? 'MANUAL' : activeSession.value?.subjectSource || 'UNKNOWN'
  const tempUserMessage = {
    id: userMsgId,
    sessionId: activeSessionId.value,
    role: 'user',
    content,
    subjectId: selectedSubjectId.value,
    subjectName: activeSession.value?.subjectName || null,
    subjectSource: selectedSubjectId.value ? 'MANUAL' : activeSession.value?.subjectSource || 'UNKNOWN',
    createTime: now
  }

  streamingContent = ''
  streamingText.value = ''
  streamingSubjectName.value = activeSession.value?.subjectName || ''
  isStreaming.value = true
  autoScrollEnabled.value = true
  messages.value = [...messages.value, tempUserMessage]
  inputMessage.value = ''
  submitting.value = true
  streamingSessionId.value = activeSessionId.value
  scrollToBottom(true)

  const buildFinalAssistant = (overrides = {}) => ({
    id: assistantMsgId,
    sessionId: activeSessionId.value,
    role: 'assistant',
    content: streamingContent,
    subjectId: selectedSubjectId.value,
    subjectName: streamingSubjectName.value || activeSession.value?.subjectName || null,
    subjectSource: assistantSubjectSource,
    createTime: new Date().toISOString(),
    streaming: false,
    failed: false,
    stopped: false,
    ...overrides
  })

  try {
    const stream = streamQaMessageApi(activeSessionId.value, {
      content,
      subjectId: selectedSubjectId.value || undefined,
      exerciseReviewContext: exerciseReviewContext || undefined
    }, {
      onDelta(chunk) {
        streamingContent += chunk || ''
        flushStreamingMessage()
      },
      onComplete(payload) {
        cancelPendingStreamFlush()
        const data = payload?.data || payload
        const result = data || payload
        if (result?.session) {
          syncSession(result.session)
          activeSessionId.value = result.session.id
          selectedSubjectId.value = result.session.subjectId || null
        }
        const currentMessages = [...messages.value]
        const userIndex = currentMessages.findIndex(m => m.id === userMsgId)
        if (userIndex >= 0 && result?.userMessage) {
          currentMessages[userIndex] = result.userMessage
        }
        const finalAssistant = result?.assistantMessage
          ? { ...result.assistantMessage, streaming: false, failed: false, stopped: false }
          : buildFinalAssistant()
        currentMessages.push(finalAssistant)
        messages.value = currentMessages
        streamingContent = ''
        streamingText.value = ''
        isStreaming.value = false
        clearPendingExerciseReviewContext()
        scrollToBottom(true)
      }
    })
    streamingController.value = stream
    await stream.completion
  } catch (error) {
    cancelPendingStreamFlush()
    const isAborted = error?.name === 'AbortError'
    const finalContent = streamingContent || ''
    const finalAssistant = isAborted
      ? buildFinalAssistant({ content: finalContent, stopped: true })
      : buildFinalAssistant({ content: finalContent || '生成失败，请重试', failed: true })
    messages.value = [...messages.value, finalAssistant]
    streamingContent = ''
    streamingText.value = ''
    isStreaming.value = false
    if (!isAborted) {
      ElMessage.error(error.message || '发送失败')
    }
  } finally {
    cancelPendingStreamFlush()
    streamingContent = ''
    streamingText.value = ''
    isStreaming.value = false
    submitting.value = false
    streamingController.value = null
    streamingSessionId.value = null
    scrollToBottom(true)
  }
}

onMounted(async () => {
  const routeSubjectId = Number(route.query.subjectId)
  const routeQuery = typeof route.query.query === 'string' ? route.query.query.trim() : ''
  if (Number.isFinite(routeSubjectId) && routeSubjectId > 0) {
    selectedSubjectId.value = routeSubjectId
  }
  if (routeQuery) {
    inputMessage.value = routeQuery
  }
  loadPendingExerciseReviewContext()

  try {
    const sessionRes = await startStudySessionApi({
      bizType: 'QA_CHAT',
      actionDesc: 'AI问答学习'
    })
    studySessionId.value = sessionRes?.data?.sessionId || null
  } catch {
    // ignore
  }

  try {
    await loadSubjects()
    await loadSessions()
    if (pendingExerciseReviewContext.value?.subjectId) {
      selectedSubjectId.value = pendingExerciseReviewContext.value.subjectId
    }
    if (routeQuery && pendingExerciseReviewContext.value) {
      await sendMessage()
    }
  } catch (error) {
    ElMessage.error(error.message || '页面初始化失败')
  }
})

onBeforeUnmount(async () => {
  abortStreaming()
  if (searchTimer) clearTimeout(searchTimer)
  if (scrollFrameId) {
    cancelAnimationFrame(scrollFrameId)
  }
  if (streamRenderFrameId) {
    cancelAnimationFrame(streamRenderFrameId)
  }
  if (streamFlushTimer) {
    clearTimeout(streamFlushTimer)
  }
  if (studySessionId.value) {
    try {
      await endStudySessionApi({ sessionId: studySessionId.value })
    } catch {
      // ignore
    }
  }
})
</script>

<style scoped>
.qa-chat-page {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 16px;
  min-height: calc(100vh - 120px);
}

.session-card,
.chat-card {
  height: calc(100vh - 120px);
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.panel-header-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.session-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.session-item {
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  background: #fff;
  padding: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.session-checkbox {
  flex-shrink: 0;
}

.batch-delete-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  margin-top: 8px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 10px;
}

.batch-count {
  font-size: 13px;
  color: #ef4444;
  font-weight: 500;
}

.session-item.active {
  border-color: #409eff;
  background: #ecf5ff;
}

.session-content {
  flex: 1;
  text-align: left;
  cursor: pointer;
}

.session-title {
  font-weight: 600;
  color: #303133;
}

.session-meta {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  color: #909399;
  font-size: 12px;
}

.delete-btn {
  flex-shrink: 0;
}

.session-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.rename-btn {
  flex-shrink: 0;
}

.chat-card :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  height: calc(100% - 56px);
}

.chat-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.chat-subject-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}

.chat-tools {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chat-next-actions {
  margin-top: 14px;
  padding: 14px 16px;
  border: 1px solid #e0e7ff;
  border-radius: 14px;
  background: linear-gradient(135deg, #f8fbff, #f5f3ff);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.next-actions-text {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.next-actions-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.next-actions-desc {
  font-size: 12px;
  color: #606266;
}

.next-actions-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.search-input {
  width: 180px;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding-right: 8px;
}

.message-row {
  display: flex;
  margin-bottom: 16px;
}

.user-row {
  justify-content: flex-end;
}

.assistant-row {
  justify-content: flex-start;
}

.message-bubble {
  max-width: 75%;
  border-radius: 14px;
  padding: 12px 14px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.message-text {
  white-space: pre-wrap;
}


.user-bubble {
  background: #409eff;
  color: #fff;
}

.assistant-bubble {
  background: #f5f7fa;
  color: #303133;
}

.message-role {
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 6px;
}

.message-content {
  word-break: break-word;
}

.message-content.markdown-body {
  white-space: normal;
}

.message-content.markdown-body :deep(p),
.message-content.markdown-body :deep(ul),
.message-content.markdown-body :deep(ol),
.message-content.markdown-body :deep(pre) {
  margin: 0 0 12px;
}

.message-content.markdown-body :deep(pre) {
  overflow-x: auto;
  padding: 12px;
  border-radius: 10px;
  background: #111827;
  color: #f9fafb;
}

.message-content.markdown-body :deep(code) {
  font-family: Consolas, Monaco, monospace;
}

.message-content.markdown-body :deep(a) {
  color: #409eff;
}

.message-content.markdown-body :deep(p:last-child),
.message-content.markdown-body :deep(ul:last-child),
.message-content.markdown-body :deep(ol:last-child),
.message-content.markdown-body :deep(pre:last-child) {
  margin-bottom: 0;
}

.message-footer {
  margin-top: 8px;
  display: flex;
  gap: 12px;
  font-size: 12px;
  opacity: 0.8;
}

.message-actions {
  display: flex;
  justify-content: flex-start;
  margin-top: 4px;
}

.copy-btn {
  background: none;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  padding: 2px 8px;
  transition: background-color 0.2s, border-color 0.2s;
}

.copy-btn:hover {
  background-color: #f5f7fa;
  border-color: #409eff;
}

.composer {
  border-top: 1px solid #ebeef5;
  padding-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.subject-select {
  width: 240px;
}

.composer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.composer-tip {
  color: #909399;
  font-size: 12px;
}

.composer-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
}

.streaming-indicator {
  color: #409eff;
  font-size: 12px;
  margin-right: 8px;
}

.failed-indicator {
  color: #f56c6c;
  font-size: 12px;
  margin-right: 8px;
}

.stopped-indicator {
  color: #e6a23c;
  font-size: 12px;
  margin-right: 8px;
}

@media (max-width: 960px) {
  .qa-chat-page {
    grid-template-columns: 1fr;
  }

  .session-card,
  .chat-card {
    height: auto;
  }
}
</style>
