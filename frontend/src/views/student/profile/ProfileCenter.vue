<template>
  <div class="profile-page animate-fade-up">
    <el-row :gutter="20">
      <!-- 左栏：头像 + 基本信息 -->
      <el-col :span="8">
        <el-card class="avatar-card">
          <div class="avatar-section">
            <!-- 头像展示 -->
            <div class="avatar-wrapper" @click="triggerUpload">
              <img v-if="avatarPreview" :src="avatarPreview" class="avatar-img" alt="头像" />
              <div v-else class="avatar-placeholder">
                <span class="avatar-initial-big">{{ initial }}</span>
              </div>
              <div class="avatar-overlay">
                <span>点击上传</span>
              </div>
            </div>

            <!-- 隐藏的 file input -->
            <input
              ref="fileInputRef"
              type="file"
              accept="image/jpeg,image/png,image/gif,image/webp"
              style="display:none"
              @change="onFileSelected"
            />

            <!-- 上传中/预览操作 -->
            <div v-if="pendingFile" class="avatar-actions">
              <el-button type="primary" size="small" :loading="uploading" @click="confirmUpload">
                确认上传
              </el-button>
              <el-button size="small" @click="cancelUpload">取消</el-button>
            </div>

            <div class="profile-name">{{ authStore.user?.nickname || authStore.user?.username }}</div>
            <el-tag size="small" type="success">{{ authStore.user?.roleCode }}</el-tag>
          </div>

          <el-divider />

          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="用户名">{{ authStore.user?.username }}</el-descriptions-item>
            <el-descriptions-item label="昵称">{{ authStore.user?.nickname }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <!-- 右栏：修改资料 + 修改密码 -->
      <el-col :span="16">
        <el-card style="margin-bottom: 20px;">
          <template #header>修改资料</template>
          <el-form :model="profileForm" label-width="80px" style="max-width: 420px;">
            <el-form-item label="昵称">
              <el-input v-model="profileForm.nickname" placeholder="请输入新昵称" />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="profileLoading" @click="submitProfile">保存修改</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <el-card>
          <template #header>修改密码</template>
          <el-form :model="passwordForm" label-width="80px" style="max-width: 420px;">
            <el-form-item label="旧密码">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入旧密码" />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码（至少6位）" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="passwordLoading" @click="submitPassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../../store/auth'
import { updateProfileApi, changePasswordApi, uploadAvatarApi } from '../../../api/user'
import { currentUserApi } from '../../../api/auth'

const authStore = useAuthStore()

const profileForm = ref({ nickname: authStore.user?.nickname || '', email: '', phone: '' })
const passwordForm = ref({ oldPassword: '', newPassword: '' })
const profileLoading = ref(false)
const passwordLoading = ref(false)

onMounted(async () => {
  try {
    const res = await currentUserApi()
    const user = res.data
    profileForm.value.nickname = user.nickname || ''
    profileForm.value.email = user.email || ''
    profileForm.value.phone = user.phone || ''
  } catch {
    // fallback: keep defaults from authStore
  }
})

// 头像相关
const fileInputRef = ref(null)
const pendingFile = ref(null)
const avatarPreview = ref(authStore.user?.avatarUrl || null)
const uploading = ref(false)

const initial = computed(() => {
  const name = authStore.user?.nickname || authStore.user?.username || '?'
  return name.charAt(0).toUpperCase()
})

const triggerUpload = () => fileInputRef.value?.click()

const onFileSelected = (e) => {
  const file = e.target.files[0]
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 5 MB')
    return
  }
  pendingFile.value = file
  avatarPreview.value = URL.createObjectURL(file)
  // reset input so same file can be reselected
  e.target.value = ''
}

const confirmUpload = async () => {
  if (!pendingFile.value) return
  try {
    uploading.value = true
    const formData = new FormData()
    formData.append('file', pendingFile.value)
    const res = await uploadAvatarApi(formData)
    authStore.updateAvatar(res.data.avatarUrl)
    avatarPreview.value = res.data.avatarUrl
    pendingFile.value = null
    ElMessage.success('头像更新成功')
  } catch (e) {
    ElMessage.error(e.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

const cancelUpload = () => {
  pendingFile.value = null
  avatarPreview.value = authStore.user?.avatarUrl || null
}

const submitProfile = async () => {
  try {
    profileLoading.value = true
    const res = await updateProfileApi(profileForm.value)
    authStore.updateNickname(res.data.nickname)
    ElMessage.success('资料更新成功')
  } catch (e) {
    ElMessage.error(e.message || '更新失败')
  } finally {
    profileLoading.value = false
  }
}

const submitPassword = async () => {
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword) {
    ElMessage.warning('请填写完整')
    return
  }
  if (passwordForm.value.newPassword.length < 6) {
    ElMessage.warning('新密码至少6位')
    return
  }
  try {
    passwordLoading.value = true
    await changePasswordApi(passwordForm.value)
    ElMessage.success('密码修改成功')
    passwordForm.value = { oldPassword: '', newPassword: '' }
  } catch (e) {
    ElMessage.error(e.message || '修改失败')
  } finally {
    passwordLoading.value = false
  }
}
</script>

<style scoped>
.profile-page {
  max-width: 900px;
}

.avatar-card {
  text-align: center;
}

.avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 8px 0 4px;
}

.avatar-wrapper {
  position: relative;
  width: 96px;
  height: 96px;
  border-radius: 50%;
  cursor: pointer;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.35);
  transition: box-shadow 0.2s;
}

.avatar-wrapper:hover {
  box-shadow: 0 8px 24px rgba(99, 102, 241, 0.5);
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-initial-big {
  font-size: 40px;
  font-weight: 700;
  color: #fff;
}

.avatar-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  opacity: 0;
  transition: opacity 0.2s;
  border-radius: 50%;
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.avatar-actions {
  display: flex;
  gap: 8px;
}

.profile-name {
  font-size: 18px;
  font-weight: 700;
  color: #1e1b4b;
}
</style>
