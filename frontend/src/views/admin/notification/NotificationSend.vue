<template>
  <div class="notification-send">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>发送通知</span>
        </div>
      </template>

      <el-form :model="form" label-width="100px" style="max-width: 600px;">
        <el-form-item label="通知类型">
          <el-select v-model="form.type" placeholder="选择通知类型" style="width: 100%;">
            <el-option label="系统通知" value="SYSTEM" />
            <el-option label="提醒通知" value="REMIND" />
            <el-option label="成就通知" value="ACHIEVEMENT" />
            <el-option label="复习提醒" value="REVIEW" />
          </el-select>
        </el-form-item>

        <el-form-item label="发送范围">
          <el-radio-group v-model="sendScope" @change="handleScopeChange">
            <el-radio label="broadcast">全站广播</el-radio>
            <el-radio label="role">按角色发送</el-radio>
            <el-radio label="users">指定用户</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item v-if="sendScope === 'role'" label="目标角色">
          <el-select v-model="form.targetRole" placeholder="选择角色" style="width: 100%;">
            <el-option label="学生" value="USER" />
            <el-option label="老师" value="TEACHER" />
            <el-option label="管理员" value="ADMIN" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="sendScope === 'users'" label="用户ID列表">
          <el-input
            v-model="userIdsInput"
            type="textarea"
            :rows="3"
            placeholder="输入用户ID，每行一个或用逗号分隔"
          />
        </el-form-item>

        <el-form-item label="通知标题" required>
          <el-input v-model="form.title" placeholder="输入通知标题" maxlength="50" show-word-limit />
        </el-form-item>

        <el-form-item label="通知内容" required>
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="5"
            placeholder="输入通知内容"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSend" :loading="sending">
            {{ sendButtonText }}
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { sendNotificationApi, sendToStudentsApi, broadcastNotificationApi } from '@/api/notification'

const sendScope = ref('broadcast')
const userIdsInput = ref('')
const sending = ref(false)

const form = ref({
  type: 'SYSTEM',
  title: '',
  content: '',
  targetRole: 'USER',
  userIds: []
})

const sendButtonText = computed(() => {
  switch (sendScope.value) {
    case 'broadcast': return '发送全站广播'
    case 'role': return '发送给学生'
    case 'users': return '发送通知'
    default: return '发送'
  }
})

function handleScopeChange() {
  form.value.userIds = []
  userIdsInput.value = ''
}

async function handleSend() {
  if (!form.value.title.trim()) {
    ElMessage.warning('请输入通知标题')
    return
  }
  if (!form.value.content.trim()) {
    ElMessage.warning('请输入通知内容')
    return
  }

  sending.value = true
  try {
    const requestData = {
      type: form.value.type,
      title: form.value.title,
      content: form.value.content
    }

    if (sendScope.value === 'role') {
      requestData.targetRole = form.value.targetRole
      await sendNotificationApi(requestData)
    } else if (sendScope.value === 'users') {
      const ids = userIdsInput.value
        .split(/[\n,]/)
        .map(s => parseInt(s.trim()))
        .filter(n => !isNaN(n))
      if (ids.length === 0) {
        ElMessage.warning('请输入有效的用户ID')
        sending.value = false
        return
      }
      requestData.userIds = ids
      await sendNotificationApi(requestData)
    } else {
      await broadcastNotificationApi(requestData)
    }

    ElMessage.success('通知发送成功')
    form.value.title = ''
    form.value.content = ''
    userIdsInput.value = ''
  } catch (e) {
    ElMessage.error(e.message || '发送失败')
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.notification-send {
  padding: 20px;
}

.card-header {
  font-size: 16px;
  font-weight: 600;
}
</style>
