<template>
  <div class="message-center">
    <div class="page-header">
      <h2>消息中心</h2>
      <el-button v-if="unreadCount > 0" type="primary" plain @click="markAllRead">全部已读</el-button>
    </div>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="提醒" name="REMIND">
        <template #label>
          <span>提醒 <el-badge :value="unreadCountObj.remind" :hidden="!unreadCountObj.remind" /></span>
        </template>
      </el-tab-pane>
      <el-tab-pane label="成就" name="ACHIEVEMENT">
        <template #label>
          <span>成就 <el-badge :value="unreadCountObj.achievement" :hidden="!unreadCountObj.achievement" /></span>
        </template>
      </el-tab-pane>
      <el-tab-pane label="系统" name="SYSTEM">
        <template #label>
          <span>系统 <el-badge :value="unreadCountObj.system" :hidden="!unreadCountObj.system" /></span>
        </template>
      </el-tab-pane>
    </el-tabs>

    <div class="message-list" v-loading="loading">
      <div v-if="messages.length === 0" class="empty-state">
        <div class="empty-icon">📭</div>
        <div class="empty-text">暂无消息</div>
      </div>

      <div
        v-for="msg in messages"
        :key="msg.id"
        class="message-item"
        :class="{ unread: !msg.isRead }"
        @click="handleRead(msg)"
      >
        <div class="message-icon">
          {{ getTypeIcon(msg.type) }}
        </div>
        <div class="message-content">
          <div class="message-title">{{ msg.title }}</div>
          <div class="message-body">{{ msg.content }}</div>
          <div class="message-time">{{ msg.createTime }}</div>
        </div>
        <div class="message-actions">
          <el-button type="danger" size="small" text @click.stop="handleDelete(msg.id)">删除</el-button>
        </div>
      </div>
    </div>

    <el-pagination
      v-if="total > 0"
      class="pagination"
      :current-page="page"
      :page-size="20"
      :total="total"
      layout="prev, pager, next"
      @current-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMessagesApi, getUnreadCountApi, markReadApi, markAllReadApi, deleteMessageApi } from '@/api/message'

const activeTab = ref('all')
const messages = ref([])
const unreadCount = ref(0)
const unreadCountObj = ref({})
const loading = ref(false)
const page = ref(1)
const total = ref(0)
let pollTimer = null

function getTypeIcon(type) {
  const icons = {
    REMIND: '🔔',
    ACHIEVEMENT: '🏆',
    SYSTEM: '⚙️',
    REVIEW: '📖'
  }
  return icons[type] || '📌'
}

async function fetchMessages() {
  loading.value = true
  try {
    const params = { page: page.value, size: 20 }
    if (activeTab.value !== 'all') {
      params.type = activeTab.value
    }
    const res = await getMessagesApi(params)
    messages.value = res.data.list
    total.value = res.data.total
  } catch (e) {
    ElMessage.error('获取消息失败')
  } finally {
    loading.value = false
  }
}

async function fetchUnreadCount() {
  try {
    const res = await getUnreadCountApi()
    unreadCountObj.value = res.data
    unreadCount.value = res.data.total
  } catch (e) {
    // ignore
  }
}

async function handleRead(msg) {
  if (!msg.isRead) {
    await markReadApi(msg.id)
    msg.isRead = 1
    fetchUnreadCount()
  }
}

async function markAllRead() {
  await markAllReadApi()
  ElMessage.success('已全部标记为已读')
  fetchMessages()
  fetchUnreadCount()
}

async function handleDelete(id) {
  await ElMessageBox.confirm('确定要删除这条消息吗？', '提示')
  await deleteMessageApi(id)
  ElMessage.success('删除成功')
  fetchMessages()
  fetchUnreadCount()
}

function handleTabChange() {
  page.value = 1
  fetchMessages()
}

function handlePageChange(p) {
  page.value = p
  fetchMessages()
}

onMounted(() => {
  fetchMessages()
  fetchUnreadCount()
  pollTimer = setInterval(() => {
    fetchUnreadCount()
    fetchMessages()
  }, 30000)
})

onBeforeUnmount(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
  }
})
</script>

<style scoped>
.message-center {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  color: #1e1b4b;
}

.message-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 20px;
}

.message-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 16px;
  background: #fff;
  border-radius: 12px;
  border: 1px solid #eee;
  cursor: pointer;
  transition: all 0.2s;
}

.message-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.message-item.unread {
  background: #f0f9ff;
  border-color: #e0f2fe;
}

.message-icon {
  font-size: 28px;
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f3ff;
  border-radius: 12px;
}

.message-content {
  flex: 1;
}

.message-title {
  font-weight: 600;
  color: #1e1b4b;
  margin-bottom: 4px;
}

.message-body {
  color: #6b7280;
  font-size: 13px;
  line-height: 1.5;
  margin-bottom: 8px;
}

.message-time {
  color: #9ca3af;
  font-size: 12px;
}

.message-actions {
  display: flex;
  gap: 8px;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.empty-text {
  color: #9ca3af;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}
</style>
