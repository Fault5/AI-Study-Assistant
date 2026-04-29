<template>
  <div class="auth-root">
    <!-- 左侧装饰面板 -->
    <div class="auth-left">
      <div class="left-content">
        <div class="brand-logo">🚀</div>
        <h1 class="brand-title">加入我们</h1>
        <p class="brand-desc">创建你的专属学习空间<br />开启 AI 辅助学习新体验</p>

        <div class="steps">
          <div class="step-item" v-for="(s, i) in steps" :key="i">
            <div class="step-num">{{ i + 1 }}</div>
            <span>{{ s }}</span>
          </div>
        </div>
      </div>

      <div class="deco-circle c1" />
      <div class="deco-circle c2" />
      <div class="deco-circle c3" />
    </div>

    <!-- 右侧表单区 -->
    <div class="auth-right">
      <div class="form-card">
        <div class="form-header">
          <h2 class="form-title">创建账号 ✨</h2>
          <p class="form-sub">填写信息，开始你的学习之旅</p>
        </div>

        <div class="form-body">
          <div class="field-group">
            <label class="field-label">用户名</label>
            <div class="field-input-wrap">
              <span class="field-prefix">👤</span>
              <input v-model="form.username" class="field-input" placeholder="设置登录用户名" @keyup.enter="submit" />
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">昵称</label>
            <div class="field-input-wrap">
              <span class="field-prefix">✏️</span>
              <input v-model="form.nickname" class="field-input" placeholder="你的显示名称" @keyup.enter="submit" />
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">密码</label>
            <div class="field-input-wrap">
              <span class="field-prefix">🔒</span>
              <input
                v-model="form.password"
                class="field-input"
                :type="showPwd ? 'text' : 'password'"
                placeholder="至少 6 位"
                @keyup.enter="submit"
              />
              <span class="field-suffix" @click="showPwd = !showPwd">
                {{ showPwd ? '🙈' : '👁️' }}
              </span>
            </div>
          </div>

          <!-- 图形验证码 -->
          <div class="field-group">
            <label class="field-label">图形验证码</label>
            <div class="captcha-row">
              <div class="field-input-wrap captcha-input-wrap">
                <span class="field-prefix">🔢</span>
                <input v-model="form.captchaCode" class="field-input" placeholder="请输入图形验证码" @keyup.enter="submit" />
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

          <!-- 邮箱验证 (仅当启用时显示) -->
          <template v-if="emailVerificationEnabled">
            <div class="field-group">
              <label class="field-label">邮箱</label>
              <div class="field-input-wrap">
                <span class="field-prefix">📧</span>
                <input v-model="form.email" class="field-input" placeholder="请输入邮箱" @keyup.enter="submit" />
              </div>
            </div>
            <div class="field-group">
              <label class="field-label">邮箱验证码</label>
              <div class="captcha-row">
                <div class="field-input-wrap captcha-input-wrap">
                  <span class="field-prefix">✉️</span>
                  <input v-model="form.emailOtp" class="field-input" placeholder="请输入邮箱验证码" @keyup.enter="submit" />
                </div>
                <button
                  class="otp-btn"
                  :disabled="countdown > 0 || sendingOtp"
                  @click="sendOtp"
                >
                  {{ sendingOtp ? '发送中...' : countdown > 0 ? `${countdown}s后重试` : '发送验证码' }}
                </button>
              </div>
            </div>
          </template>

          <button class="submit-btn" :class="{ loading }" @click="submit" :disabled="loading">
            <span v-if="!loading">注 册</span>
            <span v-else class="btn-loader" />
          </button>

          <div class="form-footer">
            <router-link to="/login" class="link-btn">已有账号？去登录 →</router-link>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { registerApi, sendEmailOtpApi } from '../../api/auth'
import { useAuthStore } from '../../store/auth'
import request from '../../api/request'

const router = useRouter()
const authStore = useAuthStore()
const form = reactive({ username: '', nickname: '', password: '', captchaCode: '', email: '', emailOtp: '' })
const loading = ref(false)
const showPwd = ref(false)

const captchaId = ref('')
const captchaImage = ref('')
const emailVerificationEnabled = ref(false)
const countdown = ref(0)
const sendingOtp = ref(false)
let countdownTimer = null

const steps = [
  '注册账号，建立个人学习档案',
  '与 AI 对话，探索知识边界',
  '完成练习，巩固薄弱知识点',
  '查看总结，见证自己的成长',
]

async function refreshCaptcha() {
  try {
    const res = await request.get('/auth/captcha')
    const data = res.data || res
    captchaId.value = data.captchaId
    captchaImage.value = data.imageBase64
  } catch (e) {
    ElMessage.error('验证码加载失败，请刷新')
  }
}

async function checkEmailVerification() {
  try {
    const res = await request.get('/auth/email-verification-status')
    const data = res.data !== undefined ? res.data : res
    emailVerificationEnabled.value = data === true
  } catch (e) {
    emailVerificationEnabled.value = false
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
      scene: 'REGISTER'
    })
    ElMessage.success('验证码已发送，请查收邮箱')
    countdown.value = 60
    countdownTimer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) clearInterval(countdownTimer)
    }, 1000)
  } catch (e) {
    ElMessage.error(e.message || '发送失败，请检查图形验证码')
    await refreshCaptcha()
    form.captchaCode = ''
  } finally {
    sendingOtp.value = false
  }
}

const submit = async () => {
  if (!form.username || !form.nickname || !form.password) {
    ElMessage.warning('请填写所有字段')
    return
  }
  if (form.password.length < 6) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  if (!emailVerificationEnabled.value && !form.captchaCode) {
    ElMessage.warning('请填写图形验证码')
    return
  }
  if (emailVerificationEnabled.value) {
    if (!form.email) {
      ElMessage.warning('请填写邮箱')
      return
    }
    if (!form.emailOtp) {
      ElMessage.warning('请填写邮箱验证码')
      return
    }
  }
  try {
    loading.value = true
    const res = await registerApi({ ...form, captchaId: captchaId.value })
    const payload = res?.data || res
    authStore.setAuth(payload)
    ElMessage.success('注册成功，欢迎加入！')
    router.push('/student/dashboard')
  } catch (error) {
    ElMessage.error(error.message || '注册失败')
    // 邮箱验证未开启时才刷新验证码（开启时验证码已在发送OTP时消耗，注册不校验）
    if (!emailVerificationEnabled.value) {
      await refreshCaptcha()
      form.captchaCode = ''
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  refreshCaptcha()
  checkEmailVerification()
})

onUnmounted(() => {
  if (countdownTimer) clearInterval(countdownTimer)
})
</script>

<style scoped>
.auth-root {
  display: flex;
  min-height: 100vh;
  background: #f0f2f8;
}

.auth-left {
  width: 45%;
  background: linear-gradient(150deg, #0f172a 0%, #1e293b 50%, #1e3a5f 100%);
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

.left-content {
  position: relative;
  z-index: 2;
  padding: 48px;
  color: #fff;
}

.brand-logo {
  font-size: 52px;
  margin-bottom: 16px;
  display: inline-block;
  animation: float 3s ease-in-out infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50%       { transform: translateY(-10px); }
}

.brand-title {
  font-size: 36px;
  font-weight: 800;
  margin: 0 0 14px;
  background: linear-gradient(90deg, #93c5fd, #e0e7ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.brand-desc {
  font-size: 15px;
  color: rgba(255,255,255,0.7);
  line-height: 1.8;
  margin-bottom: 36px;
}

.steps { display: flex; flex-direction: column; gap: 14px; }

.step-item {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 14px;
  color: rgba(255,255,255,0.85);
}

.step-num {
  width: 28px; height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3b82f6, #60a5fa);
  display: flex; align-items: center; justify-content: center;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(59,130,246,0.4);
}

.deco-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255,255,255,0.04);
  pointer-events: none;
}

.c1 { width: 320px; height: 320px; top: -100px; right: -100px; }
.c2 { width: 200px; height: 200px; bottom: -60px; left: -60px; }
.c3 { width: 100px; height: 100px; top: 50%; right: 60px; transform: translateY(-50%); background: rgba(96,165,250,0.1); }

.auth-right {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
}

.form-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 24px;
  padding: 44px 40px;
  box-shadow: 0 8px 48px rgba(99,102,241,0.12);
  animation: scale-in 0.4s cubic-bezier(0.4,0,0.2,1) both;
}

@keyframes scale-in {
  from { opacity: 0; transform: scale(0.94) translateY(12px); }
  to   { opacity: 1; transform: scale(1) translateY(0); }
}

.form-header { margin-bottom: 32px; }
.form-title { font-size: 26px; font-weight: 800; color: #0f172a; margin: 0 0 6px; }
.form-sub   { font-size: 14px; color: #94a3b8; margin: 0; }

.form-body { display: flex; flex-direction: column; gap: 18px; }

.field-group { display: flex; flex-direction: column; gap: 7px; }
.field-label { font-size: 13px; font-weight: 600; color: #374151; }

.field-input-wrap {
  display: flex;
  align-items: center;
  background: #f8fafc;
  border: 1.5px solid #e2e8f0;
  border-radius: 12px;
  padding: 0 14px;
  transition: border-color 0.2s, box-shadow 0.2s;
  gap: 10px;
}

.field-input-wrap:focus-within {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59,130,246,0.12);
  background: #fff;
}

.field-prefix, .field-suffix { font-size: 18px; flex-shrink: 0; cursor: pointer; user-select: none; }

.field-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  padding: 13px 0;
  font-size: 14px;
  color: #1e293b;
  font-family: inherit;
}

.field-input::placeholder { color: #cbd5e1; }

.captcha-row {
  display: flex;
  gap: 10px;
  align-items: stretch;
}

.captcha-input-wrap {
  flex: 1;
}

.captcha-img {
  height: 46px;
  border: 1.5px solid #e2e8f0;
  border-radius: 10px;
  cursor: pointer;
  flex-shrink: 0;
  transition: border-color 0.2s;
}

.captcha-img:hover {
  border-color: #3b82f6;
}

.captcha-placeholder {
  height: 46px;
  min-width: 100px;
  border: 1.5px solid #e2e8f0;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #94a3b8;
  cursor: pointer;
  flex-shrink: 0;
}

.otp-btn {
  flex-shrink: 0;
  padding: 0 14px;
  height: 46px;
  background: #f0f7ff;
  border: 1.5px solid #bfdbfe;
  border-radius: 10px;
  color: #3b82f6;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s;
}

.otp-btn:hover:not(:disabled) {
  background: #3b82f6;
  color: #fff;
  border-color: #3b82f6;
}

.otp-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.submit-btn {
  width: 100%;
  padding: 14px;
  background: linear-gradient(135deg, #1d4ed8, #3b82f6);
  color: #fff;
  border: none;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 700;
  cursor: pointer;
  letter-spacing: 4px;
  box-shadow: 0 4px 20px rgba(59,130,246,0.4);
  transition: all 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 50px;
  margin-top: 4px;
}

.submit-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 28px rgba(59,130,246,0.5);
}

.submit-btn:disabled { opacity: 0.75; cursor: not-allowed; }

.btn-loader {
  width: 20px; height: 20px;
  border: 3px solid rgba(255,255,255,0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.form-footer { text-align: center; }

.link-btn {
  font-size: 14px;
  color: #3b82f6;
  font-weight: 600;
  text-decoration: none;
  transition: color 0.2s;
}

.link-btn:hover { color: #1d4ed8; }

@media (max-width: 768px) {
  .auth-left { display: none; }
  .auth-right { padding: 24px 16px; }
  .form-card { padding: 32px 24px; border-radius: 18px; }
}

@media (max-width: 640px) {
  .captcha-row { flex-wrap: wrap; }
  .captcha-img,
  .captcha-placeholder,
  .otp-btn {
    width: 100%;
  }
}

@media (max-width: 480px) {
  .form-title { font-size: 22px; }
  .submit-btn { letter-spacing: 2px; }
}
</style>
