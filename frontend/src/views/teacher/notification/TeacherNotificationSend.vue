<template>
  <div class="notification-send">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>发送通知</span>
        </div>
      </template>

      <el-alert
        title="通知说明"
        type="info"
        :closable="false"
        style="margin-bottom: 20px;"
      >
        老师可以向所有学生发送通知，通知将发送到学生的消息中心。
      </el-alert>

      <el-form :model="form" label-width="100px" style="max-width: 600px;">
        <el-form-item label="通知类型">
          <el-select v-model="form.type" placeholder="选择通知类型" style="width: 100%;">
            <el-option label="系统通知" value="SYSTEM" />
            <el-option label="提醒通知" value="REMIND" />
            <el-option label="复习提醒" value="REVIEW" />
          </el-select>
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
            发送给学生
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { sendToStudentsApi } from '@/api/notification'

const sending = ref(false)

const form = ref({
  type: 'SYSTEM',
  title: '',
  content: ''
})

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
    await sendToStudentsApi({
      type: form.value.type,
      title: form.value.title,
      content: form.value.content
    })
    ElMessage.success('通知发送成功')
    form.value.title = ''
    form.value.content = ''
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
