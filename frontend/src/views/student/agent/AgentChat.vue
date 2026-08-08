<template>
  <div class="agent-chat-page">
    <div class="agent-header">
      <div class="agent-title">
        <span class="agent-icon">🧠</span>
        <div>
          <h2>智能学习助手</h2>
          <p class="agent-subtitle">AI 会自动分析你的学习情况，主动调用工具帮你规划</p>
        </div>
        <el-button class="new-chat-btn" size="small" @click="startNewChat" :disabled="loading">
          新对话
        </el-button>
      </div>
    </div>

    <div class="agent-body">
      <div class="chat-area">
        <div class="messages" ref="messagesRef">
          <div v-if="messages.length === 0" class="welcome">
            <div class="welcome-icon">🧠</div>
            <h3>你好，我是你的智能学习助手</h3>
            <p>我可以帮你：</p>
            <div class="welcome-cards">
              <div class="welcome-card" @click="sendQuickMessage('分析我的学习薄弱点，给我一份复习建议')">
                <span class="card-icon">📊</span>
                <span>分析薄弱点</span>
              </div>
              <div class="welcome-card" @click="sendQuickMessage('帮我制定本周学习计划')">
                <span class="card-icon">📅</span>
                <span>制定学习计划</span>
              </div>
              <div class="welcome-card" @click="sendQuickMessage('我有哪些错题需要今天复习？')">
                <span class="card-icon">🔄</span>
                <span>查看今日复习</span>
              </div>
              <div class="welcome-card" @click="sendQuickMessage('帮我生成一组数据结构选择题')">
                <span class="card-icon">📝</span>
                <span>生成练习</span>
              </div>
            </div>
          </div>

          <div v-for="msg in messages" :key="msg.id" class="message" :class="msg.role">
            <div class="message-avatar">{{ msg.role === 'user' ? '👤' : '🧠' }}</div>
            <div class="message-content">
              <div class="message-role">{{ msg.role === 'user' ? '我' : '智能助手' }}</div>

              <!-- Agent 思考过程 -->
              <div v-if="msg.steps && msg.steps.length > 0" class="agent-steps">
                <el-collapse>
                  <el-collapse-item :name="'steps-' + msg.id">
                    <template #title>
                      <span class="steps-title">
                        🔍 思考过程（{{ msg.steps.length }} 步）
                      </span>
                    </template>
                    <div class="step-list">
                      <div v-for="(step, idx) in msg.steps" :key="idx" class="step-item" :class="step.type.toLowerCase()">
                        <div class="step-type-badge">
                          <span v-if="step.type === 'THINK'">💭 思考</span>
                          <span v-if="step.type === 'ACT'">🔧 调用工具</span>
                          <span v-if="step.type === 'OBSERVE'">👁️ 观察结果</span>
                        </div>
                        <div class="step-detail">
                          <div v-if="step.content" class="step-thought">{{ step.content }}</div>
                          <div v-if="step.toolName" class="step-tool">工具: {{ step.toolName }}</div>
                          <div v-if="step.toolInput" class="step-input">
                            <pre>{{ formatJson(step.toolInput) }}</pre>
                          </div>
                          <div v-if="step.toolResult" class="step-output">
                            <pre>{{ formatJson(step.toolResult) }}</pre>
                          </div>
                        </div>
                      </div>
                    </div>
                  </el-collapse-item>
                </el-collapse>
              </div>

              <!-- 消息文本 -->
              <div class="message-text" v-html="renderMarkdown(msg.content)"></div>

              <!-- 学习计划卡片 -->
              <div v-if="msg.studyPlan" class="study-plan-card">
                <div class="plan-header">
                  <span class="plan-icon">📅</span>
                  <span class="plan-title">{{ msg.studyPlan.title }}</span>
                </div>
                <div class="plan-summary">{{ msg.studyPlan.summary }}</div>
                <div v-if="msg.studyPlan.steps && msg.studyPlan.steps.length > 0" class="plan-steps">
                  <div v-for="step in msg.studyPlan.steps" :key="step.order" class="plan-step">
                    <span class="step-order">{{ step.order }}</span>
                    <div class="step-info">
                      <div class="step-desc">{{ step.description }}</div>
                      <div class="step-meta">
                        <el-tag v-if="step.subjectName" size="small">{{ step.subjectName }}</el-tag>
                        <el-tag v-if="step.difficulty" size="small" type="warning">{{ step.difficulty }}</el-tag>
                        <el-tag v-if="step.questionCount" size="small" type="success">{{ step.questionCount }}题</el-tag>
                      </div>
                    </div>
                  </div>
                </div>
                <div v-if="msg.studyPlan.suggestions && msg.studyPlan.suggestions.length > 0" class="plan-suggestions">
                  <div v-for="(s, i) in msg.studyPlan.suggestions" :key="i" class="suggestion">💡 {{ s }}</div>
                </div>
              </div>

              <!-- 任务类型标签 -->
              <div v-if="msg.taskType && msg.taskType !== 'FREE_CHAT'" class="task-type-tag">
                <el-tag size="small" type="info">{{ taskTypeLabel(msg.taskType) }}</el-tag>
              </div>
            </div>
          </div>

          <!-- 加载状态 -->
          <div v-if="loading" class="message assistant">
            <div class="message-avatar">🧠</div>
            <div class="message-content">
              <div class="message-role">智能助手</div>
              <div class="loading-indicator">
                <el-icon class="is-loading"><Loading /></el-icon>
                <span>正在分析并调用工具...</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区 -->
        <div class="input-area">
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="2"
            placeholder="输入你的问题，AI 会自动分析并调用工具..."
            @keydown.enter.meta="sendMessage"
            @keydown.enter.ctrl="sendMessage"
            :disabled="loading"
          />
          <el-button type="primary" @click="sendMessage" :loading="loading" :disabled="!inputText.trim()">
            发送
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { agentChatApi } from '@/api/agent'

const messages = ref([])
const inputText = ref('')
const loading = ref(false)
const messagesRef = ref(null)

// 当前会话 ID（支持多轮对话）
let conversationId = null
let msgIdCounter = 0

const startNewChat = () => {
  messages.value = []
  conversationId = null
}

const sendMessage = async () => {
  const text = inputText.value.trim()
  if (!text || loading.value) return

  const userMsg = {
    id: ++msgIdCounter,
    role: 'user',
    content: text
  }
  messages.value.push(userMsg)
  inputText.value = ''
  loading.value = true

  await scrollToBottom()

  try {
    const reqData = {
      message: text,
      taskType: 'FREE_CHAT'
    }
    // 多轮对话：传 conversationId
    if (conversationId) {
      reqData.conversationId = conversationId
    }

    const res = await agentChatApi(reqData)
    const data = res.data || res

    // 保存 taskId 用于后续多轮
    if (data.taskId) {
      conversationId = data.taskId
    }

    const assistantMsg = {
      id: ++msgIdCounter,
      role: 'assistant',
      content: data.reply || '抱歉，处理失败了',
      steps: data.steps || [],
      taskType: data.taskType || 'FREE_CHAT',
      studyPlan: data.studyPlan || null
    }
    messages.value.push(assistantMsg)
  } catch (err) {
    ElMessage.error(err.message || '请求失败')
    messages.value.push({
      id: ++msgIdCounter,
      role: 'assistant',
      content: '抱歉，处理过程中出现了错误：' + (err.message || '未知错误')
    })
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}

const sendQuickMessage = (text) => {
  inputText.value = text
  sendMessage()
}

const scrollToBottom = async () => {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

const renderMarkdown = (text) => {
  if (!text) return ''
  let html = text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  // 代码块
  html = html.replace(/```(\w*)\n?([\s\S]*?)```/g, '<pre><code>$2</code></pre>')
  // 标题
  html = html.replace(/^### (.+)$/gm, '<h4>$1</h4>')
  html = html.replace(/^## (.+)$/gm, '<h3>$1</h3>')
  html = html.replace(/^# (.+)$/gm, '<h2>$1</h2>')
  // 加粗 + 行内代码
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
  html = html.replace(/`(.+?)`/g, '<code>$1</code>')
  // 无序列表
  html = html.replace(/^(\s*)[-*] (.+)$/gm, '$1<li>$2</li>')
  html = html.replace(/(<li>[\s\S]*?<\/li>)(?:\n(?=\s*<li>))?/g, '<ul>$1</ul>')
  // 有序列表
  html = html.replace(/^\d+\. (.+)$/gm, '<oli>$1</oli>')
  html = html.replace(/(<oli>[\s\S]*?<\/oli>)(?:\n(?=<oli>))?/g, '<ol>$1</ol>')
  html = html.replace(/<\/oli>/g, '</li>').replace(/<oli>/g, '<li>')
  // 换行（非列表/代码块内的单独换行）
  html = html.split('\n').map(line => {
    if (line.match(/^<(h[2-4]|ul|ol|pre|li)/)) return line
    if (line.trim() === '') return ''
    if (line.match(/^<li>/)) return line
    return line.replace(/\n/g, '<br>')
  }).join('\n')
  return html
}

const formatJson = (str) => {
  if (!str) return ''
  try {
    const parsed = typeof str === 'string' ? JSON.parse(str) : str
    return JSON.stringify(parsed, null, 2)
  } catch {
    return str
  }
}

const taskTypeLabel = (type) => {
  const labels = {
    STUDY_PLAN: '学习计划',
    SMART_REVIEW: '智能复习',
    WEAK_ANALYSIS: '薄弱点分析',
    FREE_CHAT: '自由对话'
  }
  return labels[type] || type
}
</script>

<style scoped>
.agent-chat-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}

.agent-header {
  padding: 16px 24px;
  background: white;
  border-bottom: 1px solid #e4e7ed;
}

.agent-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.agent-icon {
  font-size: 36px;
}

.agent-title h2 {
  margin: 0;
  font-size: 20px;
  color: #303133;
}

.agent-subtitle {
  margin: 4px 0 0;
  font-size: 13px;
  color: #909399;
}

.new-chat-btn {
  margin-left: auto;
}

.agent-body {
  flex: 1;
  overflow: hidden;
  display: flex;
}

.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: white;
  margin: 16px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

.welcome {
  text-align: center;
  padding: 40px 20px;
}

.welcome-icon {
  font-size: 56px;
  margin-bottom: 16px;
}

.welcome h3 {
  margin: 0 0 8px;
  color: #303133;
}

.welcome p {
  color: #909399;
  margin: 0 0 24px;
}

.welcome-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  max-width: 480px;
  margin: 0 auto;
}

.welcome-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
}

.welcome-card:hover {
  background: #ecf5ff;
  border-color: #409eff;
}

.card-icon {
  font-size: 24px;
}

.message {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.message-content {
  max-width: 75%;
}

.message.user .message-content {
  text-align: right;
}

.message-role {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.message-text {
  padding: 12px 16px;
  border-radius: 12px;
  background: #f5f7fa;
  line-height: 1.6;
  color: #303133;
  text-align: left;
  word-break: break-word;
}

.message-text :deep(h2),
.message-text :deep(h3),
.message-text :deep(h4) {
  margin: 8px 0 4px;
}

.message-text :deep(ul),
.message-text :deep(ol) {
  margin: 4px 0;
  padding-left: 20px;
}

.message-text :deep(li) {
  margin: 2px 0;
}

.message-text :deep(pre) {
  background: #f0f0f0;
  padding: 8px 12px;
  border-radius: 6px;
  overflow-x: auto;
  margin: 8px 0;
}

.message-text :deep(code) {
  background: rgba(0,0,0,0.06);
  padding: 1px 4px;
  border-radius: 3px;
  font-size: 13px;
}

.message-text :deep(pre code) {
  background: transparent;
  padding: 0;
}

.message.user .message-text {
  background: #409eff;
  color: white;
}

.agent-steps {
  margin-bottom: 8px;
}

.steps-title {
  font-size: 13px;
  color: #909399;
}

.step-list {
  padding: 8px 0;
}

.step-item {
  padding: 8px 12px;
  margin-bottom: 8px;
  border-radius: 8px;
  background: #fafafa;
  border-left: 3px solid #dcdfe6;
}

.step-item.think {
  border-left-color: #909399;
}

.step-item.act {
  border-left-color: #409eff;
}

.step-item.observe {
  border-left-color: #67c23a;
}

.step-type-badge {
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 4px;
}

.step-detail {
  font-size: 13px;
  color: #606266;
}

.step-thought {
  margin-bottom: 4px;
}

.step-tool {
  color: #409eff;
  font-weight: 600;
}

.step-input pre,
.step-output pre {
  background: #f5f5f5;
  padding: 8px;
  border-radius: 6px;
  font-size: 12px;
  overflow-x: auto;
  margin: 4px 0;
  max-height: 200px;
  overflow-y: auto;
}

/* 学习计划卡片 */
.study-plan-card {
  margin-top: 12px;
  padding: 16px;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border: 1px solid #bae6fd;
  border-radius: 12px;
}

.plan-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.plan-icon {
  font-size: 20px;
}

.plan-title {
  font-size: 16px;
  font-weight: 600;
  color: #0c4a6e;
}

.plan-summary {
  font-size: 13px;
  color: #075985;
  margin-bottom: 12px;
}

.plan-steps {
  margin-bottom: 12px;
}

.plan-step {
  display: flex;
  gap: 8px;
  padding: 8px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 8px;
  margin-bottom: 6px;
}

.step-order {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #0ea5e9;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}

.step-info {
  flex: 1;
}

.step-desc {
  font-size: 13px;
  color: #0c4a6e;
  margin-bottom: 4px;
}

.step-meta {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.plan-suggestions {
  border-top: 1px solid #bae6fd;
  padding-top: 8px;
}

.suggestion {
  font-size: 13px;
  color: #075985;
  margin-bottom: 4px;
}

.task-type-tag {
  margin-top: 8px;
}

.loading-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 12px;
  color: #909399;
}

.input-area {
  padding: 16px;
  border-top: 1px solid #e4e7ed;
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.input-area .el-textarea {
  flex: 1;
}
</style>
