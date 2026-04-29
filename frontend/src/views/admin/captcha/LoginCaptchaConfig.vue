<template>
  <div class="login-captcha-config">
    <el-card>
      <template #header>
        <span>登录风控配置</span>
      </template>
      <el-form :model="form" label-width="160px">
        <el-form-item label="验证模式">
          <el-radio-group v-model="form.captchaMode">
            <el-radio value="DISABLED">关闭验证</el-radio>
            <el-radio value="LOCAL">本地图形验证码</el-radio>
            <el-radio value="TENCENT">腾讯云行为验证码</el-radio>
            <el-radio value="TURNSTILE">Cloudflare Turnstile</el-radio>
          </el-radio-group>
        </el-form-item>

        <template v-if="form.captchaMode === 'TENCENT'">
          <el-form-item label="腾讯云 SecretId">
            <el-input v-model="form.secretId" placeholder="腾讯云账号 AccessKey SecretId" />
          </el-form-item>
          <el-form-item label="腾讯云 SecretKey">
            <el-input v-model="form.secretKey" type="password" show-password placeholder="腾讯云账号 AccessKey SecretKey" />
          </el-form-item>
          <el-form-item label="验证码应用ID">
            <el-input v-model="form.captchaAppId" placeholder="CaptchaAppId（从验证码控制台获取）" />
          </el-form-item>
          <el-form-item label="验证码应用密钥">
            <el-input v-model="form.appSecretKey" type="password" show-password placeholder="AppSecretKey（从验证码控制台获取）" />
          </el-form-item>
          <el-form-item>
            <el-button @click="testTencentConfig" :loading="testing" :disabled="!tencentFieldsFilled">测试连通性</el-button>
            <span v-if="tencentTestPassed" style="margin-left:10px;font-size:13px;color:#67c23a">&#10003; 连通性测试通过，可以保存</span>
            <span v-else-if="tencentFieldsFilled" style="margin-left:10px;font-size:13px;color:#909399">请先测试连通性</span>
          </el-form-item>
        </template>

        <template v-if="form.captchaMode === 'TURNSTILE'">
          <el-form-item label="Site Key">
            <el-input v-model="form.turnstileSiteKey" placeholder="Cloudflare Turnstile Site Key（公开，前端使用）" />
          </el-form-item>
          <el-form-item label="Secret Key">
            <el-input v-model="form.turnstileSecretKey" type="password" show-password placeholder="Cloudflare Turnstile Secret Key（私密，后端验证）" />
          </el-form-item>
          <el-form-item>
            <el-button @click="testTurnstileConfig" :loading="testing" :disabled="!turnstileFieldsFilled">测试连通性</el-button>
            <span v-if="turnstileTestPassed" style="margin-left:10px;font-size:13px;color:#67c23a">&#10003; 连通性测试通过，可以保存</span>
            <span v-else-if="turnstileFieldsFilled" style="margin-left:10px;font-size:13px;color:#909399">请先测试连通性</span>
          </el-form-item>
        </template>

        <template v-if="form.captchaMode === 'LOCAL'">
          <el-form-item>
            <div style="color:#909399;font-size:13px;">
              使用服务器自动生成的图形验证码，用户需要输入图片中的字符。无需额外配置。
            </div>
          </el-form-item>
        </template>

        <el-form-item label="启用状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="saveConfig" :loading="saving" :disabled="!canSave">保存配置</el-button>
          <span v-if="form.captchaMode === 'TENCENT' && !tencentTestPassed && form.enabled === 1" style="margin-left:10px;font-size:13px;color:#E6A23C">腾讯云模式需先通过连通性测试才能启用</span>
          <span v-if="form.captchaMode === 'TURNSTILE' && !turnstileTestPassed && form.enabled === 1" style="margin-left:10px;font-size:13px;color:#E6A23C">Turnstile模式需先通过连通性测试才能启用</span>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getLoginCaptchaConfigApi, saveLoginCaptchaConfigApi, testLoginCaptchaConfigApi } from '../../../api/admin'

const form = ref({
  captchaMode: 'DISABLED',
  secretId: '',
  secretKey: '',
  captchaAppId: '',
  appSecretKey: '',
  turnstileSiteKey: '',
  turnstileSecretKey: '',
  enabled: 0
})
const saving = ref(false)
const testing = ref(false)
const tencentTestPassed = ref(false)
const turnstileTestPassed = ref(false)

// 腾讯云字段是否填写完整
const tencentFieldsFilled = computed(() =>
  form.value.secretId && form.value.secretKey && form.value.captchaAppId && form.value.appSecretKey
)

// Turnstile字段是否填写完整
const turnstileFieldsFilled = computed(() =>
  form.value.turnstileSiteKey && form.value.turnstileSecretKey
)

// 切换模式时重置测试状态
watch(() => form.value.captchaMode, () => {
  tencentTestPassed.value = false
  turnstileTestPassed.value = false
})

// 修改腾讯云字段时重置
watch([
  () => form.value.secretId,
  () => form.value.secretKey,
  () => form.value.captchaAppId,
  () => form.value.appSecretKey
], () => { tencentTestPassed.value = false })

// 修改Turnstile字段时重置
watch([
  () => form.value.turnstileSiteKey,
  () => form.value.turnstileSecretKey
], () => { turnstileTestPassed.value = false })

const canSave = computed(() => {
  if (form.value.captchaMode === 'TENCENT' && form.value.enabled === 1) {
    return tencentTestPassed.value
  }
  if (form.value.captchaMode === 'TURNSTILE' && form.value.enabled === 1) {
    return turnstileTestPassed.value
  }
  return true
})

async function loadConfig() {
  try {
    const res = await getLoginCaptchaConfigApi()
    if (res.data) {
      Object.assign(form.value, res.data)
      if (res.data.captchaMode === 'TENCENT' && res.data.enabled === 1) {
        tencentTestPassed.value = true
      }
      if (res.data.captchaMode === 'TURNSTILE' && res.data.enabled === 1) {
        turnstileTestPassed.value = true
      }
    }
  } catch (e) { /* no config yet */ }
}

async function saveConfig() {
  saving.value = true
  try {
    await saveLoginCaptchaConfigApi(form.value)
    ElMessage.success('配置保存成功')
  } catch (e) {
    ElMessage.error('保存失败：' + (e?.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

async function testTencentConfig() {
  testing.value = true
  try {
    await testLoginCaptchaConfigApi({
      type: 'TENCENT',
      secretId: form.value.secretId,
      secretKey: form.value.secretKey,
      captchaAppId: form.value.captchaAppId,
      appSecretKey: form.value.appSecretKey
    })
    tencentTestPassed.value = true
    ElMessage.success('连通性测试成功')
  } catch (e) {
    tencentTestPassed.value = false
    ElMessage.error('测试失败：' + (e?.message || '请检查配置'))
  } finally {
    testing.value = false
  }
}

async function testTurnstileConfig() {
  testing.value = true
  try {
    await testLoginCaptchaConfigApi({
      type: 'TURNSTILE',
      turnstileSecretKey: form.value.turnstileSecretKey
    })
    turnstileTestPassed.value = true
    ElMessage.success('连通性测试成功')
  } catch (e) {
    turnstileTestPassed.value = false
    ElMessage.error('测试失败：' + (e?.message || '请检查配置'))
  } finally {
    testing.value = false
  }
}

onMounted(loadConfig)
</script>
