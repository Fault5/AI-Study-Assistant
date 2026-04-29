<template>
  <div class="email-config">
    <el-card>
      <template #header>
        <span>邮件服务配置</span>
      </template>
      <el-form :model="form" label-width="120px">
        <el-form-item label="SMTP 主机">
          <el-input v-model="form.smtpHost" placeholder="smtp.example.com" />
        </el-form-item>
        <el-form-item label="SMTP 端口">
          <el-input-number v-model="form.smtpPort" :min="1" :max="65535" />
        </el-form-item>
        <el-form-item label="用户名(邮箱)">
          <el-input v-model="form.username" placeholder="your@email.com" />
        </el-form-item>
        <el-form-item label="密码/授权码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="发件人名称">
          <el-input v-model="form.fromName" placeholder="AI学习助手" />
        </el-form-item>
        <el-form-item label="开启邮箱验证">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="saveConfig" :loading="saving" :disabled="!testPassed">保存配置</el-button>
          <el-button @click="showTestDialog = true">发送测试邮件</el-button>
          <span v-if="!testPassed" style="margin-left:10px;font-size:13px;color:#909399">请先发送测试邮件验证配置</span>
          <span v-else style="margin-left:10px;font-size:13px;color:#67c23a">✓ 测试通过，可以保存</span>
        </el-form-item>
      </el-form>
    </el-card>

    <el-dialog v-model="showTestDialog" title="发送测试邮件" width="400px">
      <el-input v-model="testEmail" placeholder="请输入接收测试邮件的邮箱" />
      <template #footer>
        <el-button @click="showTestDialog = false">取消</el-button>
        <el-button type="primary" @click="sendTest" :loading="testing">发送</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../../api/request'

const form = ref({ smtpHost: '', smtpPort: 587, username: '', password: '', fromName: 'AI学习助手', enabled: 0 })
const saving = ref(false)
const showTestDialog = ref(false)
const testEmail = ref('')
const testing = ref(false)
const testPassed = ref(false)

// 表单任意字段变动后，需要重新测试才能保存
watch(form, () => { testPassed.value = false }, { deep: true })

async function loadConfig() {
  try {
    const res = await request.get('/admin/email-config')
    if (res.data) {
      Object.assign(form.value, res.data)
      // 已有保存的配置视为已通过（允许直接修改后重测）
      testPassed.value = true
    }
  } catch (e) { /* no config yet */ }
}

async function saveConfig() {
  saving.value = true
  try {
    await request.put('/admin/email-config', form.value)
    ElMessage.success('配置保存成功')
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

async function sendTest() {
  testing.value = true
  try {
    await request.post('/admin/email-config/test', { ...form.value, email: testEmail.value })
    testPassed.value = true
    showTestDialog.value = false
    ElMessage.success('测试邮件发送成功，现在可以保存配置')
  } catch (e) {
    testPassed.value = false
    ElMessage.error('发送失败：' + (e?.message || '请检查SMTP配置'))
  } finally {
    testing.value = false
  }
}

onMounted(loadConfig)
</script>
