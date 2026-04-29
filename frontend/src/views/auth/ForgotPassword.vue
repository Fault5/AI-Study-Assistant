<template>
  <div class="auth-root">
    <div class="auth-right">
      <div class="form-card">
        <div class="form-header">
          <h2 class="form-title">找回密码</h2>
          <p class="form-sub">仅支持已绑定邮箱的账号</p>
        </div>

        <div class="form-body">
          <div class="field-group">
            <label class="field-label">邮箱</label>
            <div class="field-input-wrap">
              <input v-model="form.email" class="field-input" placeholder="请输入绑定邮箱" />
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">图形验证码</label>
            <div class="captcha-row">
              <div class="field-input-wrap captcha-input-wrap">
                <input
                  v-model="form.captchaCode"
                  class="field-input"
                  placeholder="请输入图形验证码"
                  @keyup.enter="sendOtp"
                />
              </div>
              <img
                v-if="captchaImage"
                :src="captchaImage"
                @click="refreshCaptcha"
                class="captcha-img"
                title="点击刷新验证码"
              />
              <div v-else class="captcha-placeholder" @click="refreshCaptcha">加载中...</div>
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">邮箱验证码</label>
            <div class="captcha-row">
              <div class="field-input-wrap captcha-input-wrap">
                <input
                  v-model="form.emailOtp"
                  class="field-input"
                  placeholder="请输入邮箱验证码"
                  @keyup.enter="submit"
                />
              </div>
              <button class="otp-btn" :disabled="countdown > 0 || sendingOtp" @click="sendOtp">
                {{ sendingOtp ? '发送中...' : countdown > 0 ? `${countdown}s后重试` : '发送验证码' }}
              </button>
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">新密码</label>
            <div class="field-input-wrap">
              <input
                v-model="form.newPassword"
                :type="showPwd ? 'text' : 'password'"
                class="field-input"
                placeholder="请输入6-20位新密码"
                @keyup.enter="submit"
              />
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">确认新密码</label>
            <div class="field-input-wrap">
              <input
                v-model="form.confirmPassword"
                :type="showPwd ? 'text' : 'password'"
                class="field-input"
                placeholder="请再次输入新密码"
                @keyup.enter="submit"
              />
              <span class="field-suffix" @click="showPwd = !showPwd">{{ showPwd ? '隐藏' : '显示' }}</span>
            </div>
          </div>
        </div>

        <button class="submit-btn" :disabled="loading" @click="submit">
          <span v-if="!loading">重置密码</span>
          <span v-else class="btn-loader" />
        </button>

        <div class="form-footer">
          <router-link to="/login" class="link-btn">返回登录 →</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { resetPasswordByEmailOtpApi, sendEmailOtpApi } from '../../api/auth'
import request from '../../api/request'

const router = useRouter()
const loading = ref(false)
const sendingOtp = ref(false)
const showPwd = ref(false)
const countdown = ref(0)
const captchaId = ref('')
const captchaImage = ref('')
let countdownTimer = null

const form = reactive({
  email: '',
  captchaCode: '',
  emailOtp: '',
  newPassword: '',
  confirmPassword: '',
})

async function refreshCaptcha() {
  try {
    const res = await request.get('/auth/captcha')
    const data = res.data || res
    captchaId.value = data.captchaId
    captchaImage.value = data.imageBase64
  } catch (e) {
    ElMessage.error('验证码加载失败，请重试')
  }
}

async function sendOtp() {
  if (!form.email) {
    ElMessage.warning('请先填写邮箱')
    return
  }
  if (!form.captchaCode) {
    ElMessage.warning('请先填写图形验证码')
    return
  }

  sendingOtp.value = true
  try {
    await sendEmailOtpApi({
      email: form.email,
      captchaId: captchaId.value,
      captchaCode: form.captchaCode,
      scene: 'RESET_PASSWORD',
    })
    ElMessage.success('验证码已发送，请查收邮箱')
    countdown.value = 60
    countdownTimer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) {
        clearInterval(countdownTimer)
      }
    }, 1000)
  } catch (e) {
    ElMessage.error(e.message || '发送失败，请检查输入后重试')
    await refreshCaptcha()
    form.captchaCode = ''
  } finally {
    sendingOtp.value = false
  }
}

async function submit() {
  if (!form.email || !form.emailOtp || !form.newPassword || !form.confirmPassword) {
    ElMessage.warning('请完整填写所有字段')
    return
  }
  if (form.newPassword.length < 6 || form.newPassword.length > 20) {
    ElMessage.warning('新密码长度需在6-20位')
    return
  }
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }

  loading.value = true
  try {
    await resetPasswordByEmailOtpApi({
      email: form.email,
      emailOtp: form.emailOtp,
      newPassword: form.newPassword,
    })
    ElMessage.success('密码重置成功，请使用新密码登录')
    router.push('/login')
  } catch (e) {
    ElMessage.error(e.message || '密码重置失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  refreshCaptcha()
})

onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
})
</script>

<style scoped>
.auth-root {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background:
    radial-gradient(circle at 10% 10%, rgba(14, 165, 233, 0.15), transparent 35%),
    radial-gradient(circle at 90% 20%, rgba(16, 185, 129, 0.13), transparent 40%),
    #f0f9ff;
}

.auth-right {
  width: 100%;
  display: flex;
  justify-content: center;
}

.form-card {
  width: 100%;
  max-width: 520px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(14, 116, 144, 0.14);
  border-radius: 22px;
  padding: 30px 28px;
  box-shadow: 0 20px 60px rgba(2, 132, 199, 0.15);
  backdrop-filter: blur(10px);
}

.form-header { margin-bottom: 20px; }
.form-title { margin: 0 0 6px; color: #0c4a6e; font-size: 26px; font-weight: 800; }
.form-sub { margin: 0; color: #64748b; font-size: 14px; }

.form-body { display: flex; flex-direction: column; gap: 14px; }
.field-group { display: flex; flex-direction: column; gap: 6px; }
.field-label { font-size: 13px; font-weight: 600; color: #334155; }

.field-input-wrap {
  display: flex;
  align-items: center;
  background: #f8fafc;
  border: 1.5px solid #dbeafe;
  border-radius: 12px;
  padding: 0 14px;
}

.field-input-wrap:focus-within {
  border-color: #0ea5e9;
  box-shadow: 0 0 0 3px rgba(14, 165, 233, 0.12);
  background: #fff;
}

.field-input {
  width: 100%;
  border: none;
  outline: none;
  background: transparent;
  padding: 13px 0;
  font-size: 14px;
  color: #1e293b;
}

.field-suffix {
  margin-left: 8px;
  color: #0f766e;
  font-size: 12px;
  cursor: pointer;
  user-select: none;
}

.captcha-row {
  display: flex;
  gap: 10px;
  align-items: stretch;
}

.captcha-input-wrap { flex: 1; }

.captcha-img {
  height: 46px;
  border: 1.5px solid #dbeafe;
  border-radius: 10px;
  cursor: pointer;
}

.captcha-placeholder {
  height: 46px;
  min-width: 110px;
  border: 1.5px solid #dbeafe;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #94a3b8;
  cursor: pointer;
}

.otp-btn {
  flex-shrink: 0;
  height: 46px;
  padding: 0 14px;
  border: 1.5px solid #67e8f9;
  border-radius: 10px;
  background: #ecfeff;
  color: #0f766e;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.otp-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.submit-btn {
  margin-top: 18px;
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, #0284c7, #0f766e);
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  cursor: pointer;
  display: flex;
  justify-content: center;
  align-items: center;
}

.submit-btn:disabled {
  opacity: 0.75;
  cursor: not-allowed;
}

.btn-loader {
  width: 20px;
  height: 20px;
  border: 3px solid rgba(255, 255, 255, 0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }

.form-footer { margin-top: 12px; text-align: center; }

.link-btn {
  color: #0f766e;
  font-size: 14px;
  text-decoration: none;
  font-weight: 600;
}

@media (max-width: 640px) {
  .auth-root { padding: 16px; }
  .form-card { padding: 24px 16px; border-radius: 16px; }
  .captcha-row { flex-wrap: wrap; }
  .captcha-img,
  .captcha-placeholder,
  .otp-btn { width: 100%; }
}
</style>
