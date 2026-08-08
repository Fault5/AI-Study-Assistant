<template>
  <div class="auth-root">
    <div class="bg-grid" />
    <div class="bg-orb orb-a" />
    <div class="bg-orb orb-b" />
    <div class="bg-orb orb-c" />
    <div class="auth-left">
      <div
        v-for="b in bubbles"
        :key="b.id"
        class="bubble"
        :style="{
          width: b.size + 'px',
          height: b.size + 'px',
          left: b.x + '%',
          bottom: b.startY + 'px',
          animationDuration: b.duration + 's',
          animationDelay: b.delay + 's',
          opacity: b.opacity,
        }"
      />

      <div class="left-content">
        <div class="brand-logo">AI+</div>
        <h1 class="brand-title">AI 学习助手</h1>
        <p class="brand-desc">智能问答 · 练习中心 · 错题本 · 学习总结</p>

        <div class="brand-badges">
          <span class="brand-badge">24h 在线</span>
          <span class="brand-badge">实时反馈</span>
          <span class="brand-badge">智能规划</span>
        </div>

        <div class="feature-list">
          <div class="feature-item" v-for="f in features" :key="f.text">
            <span class="feature-icon">{{ f.icon }}</span>
            <span>{{ f.text }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="auth-right">
      <div class="form-card">
        <div class="card-glow" />
        <div class="form-header">
          <h2 class="form-title">欢迎回来</h2>
          <p class="form-sub">登录你的学习账号</p>
        </div>

        <div class="login-mode-switch">
          <button
            class="mode-btn"
            :class="{ active: loginMode === 'password' }"
            @click="switchMode('password')"
          >
            账号密码登录
          </button>
          <button
            class="mode-btn"
            :class="{ active: loginMode === 'email' }"
            :disabled="!emailVerificationEnabled"
            @click="switchMode('email')"
          >
            邮箱验证码登录
          </button>
        </div>

        <div class="form-body" v-if="loginMode === 'password'">
          <div class="field-group">
            <label class="field-label">用户名</label>
            <div class="field-input-wrap">
              <input
                v-model="passwordForm.username"
                class="field-input"
                placeholder="请输入用户名"
                @keyup.enter="submit"
              />
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">密码</label>
            <div class="field-input-wrap">
              <input
                v-model="passwordForm.password"
                class="field-input"
                :type="showPwd ? 'text' : 'password'"
                placeholder="请输入密码"
                @keyup.enter="submit"
              />
              <span class="field-suffix" @click="showPwd = !showPwd">
                {{ showPwd ? '隐藏' : '显示' }}
              </span>
            </div>
          </div>

          <div class="field-group" v-if="loginCaptchaMode === 'LOCAL'">
            <label class="field-label">图形验证码</label>
            <div class="captcha-row">
              <div class="field-input-wrap captcha-input-wrap">
                <input
                  v-model="passwordForm.captchaCode"
                  class="field-input"
                  placeholder="请输入图形验证码"
                  @keyup.enter="submit"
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

          <div class="field-group" v-if="loginCaptchaMode === 'TENCENT'">
            <label class="field-label">行为验证</label>
            <button
              class="tencent-verify-btn"
              :class="{ verified: tencentVerified }"
              @click="triggerTencentCaptcha"
              :disabled="tencentVerified"
            >
              {{ tencentVerified ? '✓ 验证通过' : '点击进行验证' }}
            </button>
          </div>

          <div class="field-group" v-if="loginCaptchaMode === 'TURNSTILE'">
            <label class="field-label">行为验证</label>
            <div id="turnstile-container"></div>
            <button
              v-if="!turnstileVerified"
              class="turnstile-verify-btn"
              :disabled="turnstileLoading"
              @click="renderTurnstile"
            >
              {{ turnstileLoading ? '加载中...' : '点击进行验证' }}
            </button>
            <button
              v-else
              class="turnstile-verify-btn verified"
              disabled
            >
              ✓ 验证通过
            </button>
          </div>

        </div>

        <div class="form-body" v-else>
          <div class="field-group">
            <label class="field-label">邮箱</label>
            <div class="field-input-wrap">
              <input
                v-model="emailForm.email"
                class="field-input"
                placeholder="请输入绑定邮箱"
                @keyup.enter="submit"
              />
            </div>
          </div>

          <div class="field-group">
            <label class="field-label">图形验证码</label>
            <div class="captcha-row">
              <div class="field-input-wrap captcha-input-wrap">
                <input
                  v-model="emailForm.captchaCode"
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
                  v-model="emailForm.emailOtp"
                  class="field-input"
                  placeholder="请输入邮箱验证码"
                  @keyup.enter="submit"
                />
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
        </div>

        <button class="submit-btn" @click="submit" :disabled="loading">
          <span v-if="!loading">登录</span>
          <span v-else class="btn-loader" />
        </button>

        <div class="form-footer">
          <router-link to="/register" class="link-btn">没有账号？立即注册 →</router-link>
          <router-link to="/forgot-password" class="link-btn">忘记密码？邮箱找回 →</router-link>
        </div>

        <div v-if="!emailVerificationEnabled" class="tips-bar">
          当前未启用邮件验证，邮箱验证码登录不可用。
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter, isNavigationFailure } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loginApi, loginByEmailOtpApi, sendEmailOtpApi } from '../../api/auth'
import { useAuthStore } from '../../store/auth'
import request from '../../api/request'

const router = useRouter()
const authStore = useAuthStore()

const loginMode = ref('password')
const showPwd = ref(false)
const loading = ref(false)

const passwordForm = reactive({ username: '', password: '', captchaCode: '' })
const emailForm = reactive({ email: '', captchaCode: '', emailOtp: '' })

const captchaId = ref('')
const captchaImage = ref('')
const sendingOtp = ref(false)
const countdown = ref(0)
const emailVerificationEnabled = ref(false)
const loginCaptchaMode = ref('DISABLED')
const tencentCaptchaAppId = ref('')
const tencentTicket = ref('')
const tencentRandstr = ref('')
const tencentVerified = ref(false)
let tencentCaptchaInstance = null
let countdownTimer = null

// Cloudflare Turnstile
const turnstileToken = ref('')
const turnstileVerified = ref(false)
const turnstileSiteKey = ref('')
const turnstileLoading = ref(false)
let turnstileWidgetId = null

const features = [
  { icon: 'A', text: 'AI 智能问答，随时解答学习问题' },
  { icon: 'P', text: '个性化练习，针对薄弱点强化训练' },
  { icon: 'W', text: '智能错题本，掌握易错知识点' },
  { icon: 'S', text: '学习总结，量化你的成长轨迹' },
]

const bubbles = Array.from({ length: 18 }, (_, i) => ({
  id: i,
  size: Math.random() * 70 + 20,
  x: Math.random() * 100,
  startY: -(Math.random() * 100),
  duration: Math.random() * 10 + 8,
  delay: -(Math.random() * 18),
  opacity: Math.random() * 0.18 + 0.06,
}))

function switchMode(mode) {
  if (mode === 'email' && !emailVerificationEnabled.value) {
    ElMessage.warning('当前未启用邮件验证')
    return
  }
  loginMode.value = mode
}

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

async function checkLoginCaptchaStatus() {
  try {
    const res = await request.get('/auth/login-captcha-status')
    const data = res.data || res
    loginCaptchaMode.value = data.mode || 'DISABLED'
    if (data.mode === 'TENCENT' && data.captchaAppId) {
      tencentCaptchaAppId.value = data.captchaAppId
      loadTencentCaptchaSdk()
    }
    if (data.mode === 'TURNSTILE' && data.turnstileSiteKey) {
      turnstileSiteKey.value = data.turnstileSiteKey
      loadTurnstileSdk()
    }
    if (data.mode === 'LOCAL') {
      refreshCaptcha()
    }
  } catch (e) {
    loginCaptchaMode.value = 'DISABLED'
  }
}

function loadTencentCaptchaSdk() {
  return new Promise((resolve, reject) => {
    if (window.TencentCaptcha) { resolve(); return }
    const script = document.createElement('script')
    script.src = 'https://turing.captcha.qcloud.com/TJCaptcha.js'
    script.onload = resolve
    script.onerror = () => reject(new Error('验证码SDK加载失败'))
    document.head.appendChild(script)
  })
}

function loadTurnstileSdk() {
  return new Promise((resolve, reject) => {
    if (window.turnstile) { resolve(); return }
    const script = document.createElement('script')
    script.src = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit'
    script.onload = resolve
    script.onerror = () => reject(new Error('Turnstile SDK加载失败'))
    document.head.appendChild(script)
  })
}

function renderTurnstile() {
  if (turnstileVerified.value) return
  turnstileLoading.value = true
  loadTurnstileSdk().then(() => {
    // 如果已有widget先移除
    if (turnstileWidgetId !== null) {
      try { window.turnstile.remove(turnstileWidgetId) } catch (_) {}
      turnstileWidgetId = null
    }
    const container = document.getElementById('turnstile-container')
    if (!container) return
    container.innerHTML = ''
    turnstileWidgetId = window.turnstile.render(container, {
      sitekey: turnstileSiteKey.value,
      callback: (token) => {
        turnstileToken.value = token
        turnstileVerified.value = true
        turnstileLoading.value = false
      },
      'error-callback': () => {
        ElMessage.error('验证码加载失败，请重试')
        turnstileLoading.value = false
      },
      'expired-callback': () => {
        turnstileToken.value = ''
        turnstileVerified.value = false
      },
      theme: 'light',
      size: 'normal',
    })
    turnstileLoading.value = false
  }).catch(() => {
    ElMessage.error('验证码SDK加载失败，请刷新页面')
    turnstileLoading.value = false
  })
}

function triggerTencentCaptcha() {
  try {
    tencentCaptchaInstance = new window.TencentCaptcha(
      tencentCaptchaAppId.value,
      (res) => {
        if (res.ret === 0 && res.ticket) {
          tencentTicket.value = res.ticket
          tencentRandstr.value = res.randstr
          tencentVerified.value = true
        } else if (res.ret === 2) {
          // 用户主动关闭
        } else {
          ElMessage.error('验证失败，请重试')
        }
      },
      { userLanguage: 'zh-cn' }
    )
    tencentCaptchaInstance.show()
  } catch (e) {
    ElMessage.error('验证码加载失败，请刷新页面重试')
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
  if (!emailVerificationEnabled.value) {
    ElMessage.warning('当前未启用邮件验证')
    return
  }
  if (!emailForm.email) {
    ElMessage.warning('请先填写邮箱')
    return
  }
  if (!emailForm.captchaCode) {
    ElMessage.warning('请先填写图形验证码')
    return
  }
  sendingOtp.value = true
  try {
    await sendEmailOtpApi({
      email: emailForm.email,
      captchaId: captchaId.value,
      captchaCode: emailForm.captchaCode,
      scene: 'LOGIN',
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
    emailForm.captchaCode = ''
  } finally {
    sendingOtp.value = false
  }
}

async function submit() {
  if (loginMode.value === 'password') {
    if (!passwordForm.username || !passwordForm.password) {
      ElMessage.warning('请填写用户名和密码')
      return
    }
    if (loginCaptchaMode.value === 'LOCAL' && !passwordForm.captchaCode) {
      ElMessage.warning('请输入图形验证码')
      return
    }
    if (loginCaptchaMode.value === 'TENCENT' && !tencentVerified.value) {
      ElMessage.warning('请完成验证码验证')
      return
    }
    if (loginCaptchaMode.value === 'TURNSTILE' && !turnstileVerified.value) {
      ElMessage.warning('请完成验证码验证')
      return
    }
  } else {
    if (!emailForm.email || !emailForm.emailOtp) {
      ElMessage.warning('请填写邮箱和邮箱验证码')
      return
    }
  }

  try {
    loading.value = true
    let loginData
    if (loginMode.value === 'password') {
      if (loginCaptchaMode.value === 'LOCAL') {
        loginData = { ...passwordForm, captchaId: captchaId.value }
      } else if (loginCaptchaMode.value === 'TENCENT') {
        loginData = {
          username: passwordForm.username,
          password: passwordForm.password,
          tencentTicket: tencentTicket.value,
          tencentRandstr: tencentRandstr.value,
        }
      } else if (loginCaptchaMode.value === 'TURNSTILE') {
        loginData = {
          username: passwordForm.username,
          password: passwordForm.password,
          turnstileToken: turnstileToken.value,
        }
      } else {
        loginData = { username: passwordForm.username, password: passwordForm.password }
      }
    }
    const res = loginMode.value === 'password'
      ? await loginApi(loginData)
      : await loginByEmailOtpApi({ email: emailForm.email, emailOtp: emailForm.emailOtp })

    const payload = res?.data || res
    authStore.setAuth(payload)
    ElMessage.success('登录成功')

    const homePath = payload.roleCode === 'ADMIN' ? '/admin/dashboard'
      : payload.roleCode === 'TEACHER' ? '/teacher/dashboard'
      : '/student/dashboard'
    const navResult = await router.push(homePath)
    if (isNavigationFailure(navResult)) {
      ElMessage.error('跳转失败，请刷新重试')
    }
  } catch (error) {
    ElMessage.error(error.message || '登录失败')
    // 登录失败后重置验证码状态
    if (loginMode.value === 'password') {
      if (loginCaptchaMode.value === 'LOCAL') {
        await refreshCaptcha()
        passwordForm.captchaCode = ''
      } else if (loginCaptchaMode.value === 'TENCENT') {
        tencentTicket.value = ''
        tencentRandstr.value = ''
        tencentVerified.value = false
      } else if (loginCaptchaMode.value === 'TURNSTILE') {
        turnstileToken.value = ''
        turnstileVerified.value = false
        if (turnstileWidgetId !== null && window.turnstile) {
          try { window.turnstile.reset(turnstileWidgetId) } catch (_) {}
        }
      }
    }
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await Promise.all([refreshCaptcha(), checkEmailVerification(), checkLoginCaptchaStatus()])
})

onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
  if (turnstileWidgetId !== null && window.turnstile) {
    try { window.turnstile.remove(turnstileWidgetId) } catch (_) {}
  }
})
</script>

<style scoped>
.auth-root {
  display: flex;
  min-height: 100vh;
  position: relative;
  overflow: hidden;
  background: linear-gradient(130deg, #04152f 0%, #042b57 44%, #073768 100%);
}

.bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.06) 1px, transparent 1px);
  background-size: 32px 32px;
  mask-image: radial-gradient(circle at center, #000 45%, transparent 100%);
  opacity: 0.28;
  pointer-events: none;
}

.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(10px);
  pointer-events: none;
}

.orb-a {
  width: 360px;
  height: 360px;
  top: -100px;
  left: -80px;
  background: radial-gradient(circle, rgba(34, 211, 238, 0.45), rgba(34, 211, 238, 0));
}

.orb-b {
  width: 420px;
  height: 420px;
  right: -140px;
  bottom: -120px;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.42), rgba(99, 102, 241, 0));
}

.orb-c {
  width: 240px;
  height: 240px;
  top: 32%;
  left: 42%;
  background: radial-gradient(circle, rgba(16, 185, 129, 0.25), rgba(16, 185, 129, 0));
}

.auth-left {
  width: 45%;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1;
}

.bubble {
  position: absolute;
  border-radius: 50%;
  background: radial-gradient(circle at 30% 30%, rgba(255, 255, 255, 0.35), rgba(255, 255, 255, 0.02));
  border: 1px solid rgba(255, 255, 255, 0.16);
  backdrop-filter: blur(4px);
  animation: bubble-rise linear infinite;
  pointer-events: none;
}

@keyframes bubble-rise {
  0% { transform: translateY(0) translateX(0) scale(1); opacity: 0; }
  15% { opacity: inherit; }
  100% { transform: translateY(-110vh) translateX(-10px) scale(0.95); opacity: 0; }
}

.left-content {
  position: relative;
  z-index: 2;
  padding: 48px 56px;
  color: #fff;
  max-width: 520px;
}

.brand-logo {
  width: 76px;
  height: 76px;
  border-radius: 22px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
  border: 1px solid rgba(255, 255, 255, 0.35);
  background: linear-gradient(150deg, rgba(34, 211, 238, 0.34), rgba(59, 130, 246, 0.32));
  box-shadow: 0 16px 32px rgba(0, 0, 0, 0.25);
  font-size: 30px;
  font-weight: 800;
  letter-spacing: 1px;
}

.brand-title {
  font-size: 42px;
  font-weight: 800;
  margin: 0 0 10px;
  letter-spacing: 0.6px;
  text-shadow: 0 8px 20px rgba(2, 6, 23, 0.35);
}

.brand-desc {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.84);
  line-height: 1.8;
  margin-bottom: 20px;
}

.brand-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 26px;
}

.brand-badge {
  padding: 6px 12px;
  border-radius: 999px;
  font-size: 12px;
  color: #dbeafe;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(4px);
}

.feature-list { display: flex; flex-direction: column; gap: 14px; }

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.1);
  padding: 12px 16px;
  border-radius: 14px;
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.18);
  transition: transform 0.25s, box-shadow 0.25s;
}

.feature-item:hover {
  transform: translateX(6px);
  box-shadow: 0 10px 18px rgba(8, 47, 73, 0.35);
}

.feature-icon {
  width: 20px;
  text-align: center;
  font-weight: 700;
}

.auth-right {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
  z-index: 2;
}

.form-card {
  position: relative;
  width: 100%;
  max-width: 500px;
  background: linear-gradient(165deg, rgba(255, 255, 255, 0.92), rgba(255, 255, 255, 0.84));
  border: 1px solid rgba(255, 255, 255, 0.56);
  border-radius: 28px;
  padding: 36px 32px 32px;
  box-shadow: 0 24px 60px rgba(2, 6, 23, 0.36);
  backdrop-filter: blur(14px);
  overflow: hidden;
}

.card-glow {
  position: absolute;
  top: -120px;
  right: -70px;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(34, 211, 238, 0.36), rgba(34, 211, 238, 0));
  pointer-events: none;
}

.form-header { margin-bottom: 24px; }
.form-title { font-size: 28px; font-weight: 800; color: #0f172a; margin: 0 0 6px; }
.form-sub { font-size: 14px; color: #475569; margin: 0; }

.login-mode-switch {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 20px;
}

.mode-btn {
  border: 1px solid rgba(148, 163, 184, 0.42);
  background: rgba(248, 250, 252, 0.88);
  border-radius: 12px;
  padding: 11px 12px;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  cursor: pointer;
  transition: all 0.25s;
}

.mode-btn.active {
  border-color: rgba(8, 145, 178, 0.66);
  color: #0c4a6e;
  background: linear-gradient(150deg, rgba(103, 232, 249, 0.55), rgba(196, 181, 253, 0.55));
  box-shadow: 0 10px 20px rgba(14, 116, 144, 0.2);
}

.mode-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.form-body { display: flex; flex-direction: column; gap: 16px; }
.field-group { display: flex; flex-direction: column; gap: 7px; }
.field-label { font-size: 13px; font-weight: 600; color: #334155; }

.field-input-wrap {
  display: flex;
  align-items: center;
  background: rgba(248, 250, 252, 0.86);
  border: 1.5px solid rgba(148, 163, 184, 0.32);
  border-radius: 12px;
  padding: 0 14px;
  gap: 10px;
  transition: border-color 0.2s, box-shadow 0.2s, background 0.2s;
}

.field-input-wrap:focus-within {
  border-color: #0ea5e9;
  box-shadow: 0 0 0 4px rgba(14, 165, 233, 0.16);
  background: #fff;
}

.field-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  padding: 13px 0;
  font-size: 14px;
  color: #1e293b;
}

.field-suffix {
  font-size: 12px;
  color: #0f766e;
  cursor: pointer;
  user-select: none;
}

.captcha-row {
  display: flex;
  gap: 10px;
  align-items: stretch;
}

.tencent-verify-btn {
  width: 100%;
  padding: 13px 14px;
  background: linear-gradient(150deg, #ecfeff, #e0f2fe);
  border: 1.5px solid #7dd3fc;
  border-radius: 12px;
  color: #0c4a6e;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.tencent-verify-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 10px 18px rgba(14, 116, 144, 0.16);
}

.tencent-verify-btn.verified {
  background: linear-gradient(150deg, #ecfdf5, #d1fae5);
  border-color: #6ee7b7;
  color: #065f46;
  cursor: default;
}

.tencent-verify-btn:disabled {
  opacity: 0.85;
}

.turnstile-verify-btn {
  width: 100%;
  padding: 13px 14px;
  background: linear-gradient(150deg, #fff7ed, #ffedd5);
  border: 1.5px solid #fdba74;
  border-radius: 12px;
  color: #9a3412;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.turnstile-verify-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 10px 18px rgba(234, 88, 12, 0.16);
}

.turnstile-verify-btn.verified {
  background: linear-gradient(150deg, #ecfdf5, #d1fae5);
  border-color: #6ee7b7;
  color: #065f46;
  cursor: default;
}

.turnstile-verify-btn:disabled {
  opacity: 0.85;
}


.captcha-input-wrap { flex: 1; }

.captcha-img {
  height: 46px;
  border: 1.5px solid rgba(148, 163, 184, 0.32);
  border-radius: 10px;
  cursor: pointer;
  flex-shrink: 0;
  transition: transform 0.2s;
}

.captcha-img:hover {
  transform: translateY(-1px);
}

.captcha-placeholder {
  height: 46px;
  min-width: 100px;
  border: 1.5px solid rgba(148, 163, 184, 0.32);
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
  background: linear-gradient(150deg, #ecfeff, #e0f2fe);
  border: 1.5px solid #7dd3fc;
  border-radius: 10px;
  color: #0c4a6e;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: transform 0.2s, box-shadow 0.2s;
}

.otp-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 10px 18px rgba(14, 116, 144, 0.16);
}

.otp-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.submit-btn {
  width: 100%;
  margin-top: 16px;
  padding: 14px;
  background: linear-gradient(135deg, #0891b2 0%, #3b82f6 45%, #6366f1 100%);
  color: #fff;
  border: none;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 700;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 50px;
  box-shadow: 0 16px 28px rgba(37, 99, 235, 0.28);
  transition: transform 0.22s, box-shadow 0.22s;
}

.submit-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 22px 34px rgba(37, 99, 235, 0.35);
}

.submit-btn:disabled { opacity: 0.75; cursor: not-allowed; }

.btn-loader {
  width: 20px;
  height: 20px;
  border: 3px solid rgba(255, 255, 255, 0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }

.form-footer {
  margin-top: 14px;
  display: flex;
  justify-content: space-between;
  gap: 8px;
}

.link-btn {
  font-size: 13px;
  color: #0f766e;
  font-weight: 600;
  text-decoration: none;
  transition: color 0.2s, transform 0.2s;
}

.link-btn:hover {
  color: #1d4ed8;
  transform: translateY(-1px);
}

.tips-bar {
  margin-top: 14px;
  font-size: 12px;
  color: #475569;
  background: rgba(248, 250, 252, 0.82);
  border-radius: 10px;
  padding: 10px 14px;
  border: 1px solid rgba(148, 163, 184, 0.28);
}

@media (max-width: 768px) {
  .auth-root {
    background: linear-gradient(145deg, #052041 0%, #0b3a69 100%);
  }

  .auth-left { display: none; }
  .auth-right { padding: 24px 16px; }
  .form-card {
    max-width: 560px;
    padding: 28px 20px;
    border-radius: 18px;
  }
}

@media (max-width: 640px) {
  .bg-grid {
    opacity: 0.18;
  }

  .captcha-row { flex-wrap: wrap; }
  .captcha-img,
  .captcha-placeholder,
  .otp-btn { width: 100%; }
  .form-footer { flex-direction: column; align-items: center; }
}
</style>
