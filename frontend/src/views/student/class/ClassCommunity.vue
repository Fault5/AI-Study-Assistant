<template>
  <div class="class-community">
    <div class="header-row">
      <el-button text @click="$router.push('/student/class')">← 返回班级列表</el-button>
      <div class="title">班级互动</div>
      <div class="actions">
        <el-button type="primary" @click="postDialogVisible = true">发帖</el-button>
        <el-button @click="challengeDialogVisible = true">发起挑战</el-button>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card>
          <template #header>班级帖子</template>
          <el-empty v-if="posts.length === 0" description="暂无帖子" />
          <div v-else class="post-list">
            <div v-for="item in posts" :key="item.id" class="post-item">
              <div class="post-title">
                <el-tag v-if="item.postType === 'EXERCISE_ASSIGNMENT'" type="warning" size="small" style="margin-right: 6px;">练习</el-tag>
                {{ item.title }}
              </div>
              <div class="post-content">{{ item.content }}</div>
              <div v-if="item.postType === 'EXERCISE_ASSIGNMENT' && item.exerciseConfig" class="exercise-config">
                <el-descriptions :column="3" size="small" border>
                  <el-descriptions-item label="学科">{{ item.exerciseConfig.subjectName || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="知识点">{{ item.exerciseConfig.topic || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="题型">{{ item.exerciseConfig.questionType || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="难度">{{ item.exerciseConfig.difficulty || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="题数">{{ item.exerciseConfig.questionCount || '-' }}</el-descriptions-item>
                </el-descriptions>
                <el-button type="primary" size="small" style="margin-top: 8px;" @click="startExercise(item.exerciseConfig)">
                  开始做题
                </el-button>
              </div>
              <div class="post-meta">
                {{ item.nickname }} · {{ item.createTime }}
                <span class="post-actions" v-if="item.userId === authStore.user?.id">
                  <el-button size="small" text @click="editPost(item)">编辑</el-button>
                  <el-popconfirm title="确定删除此帖子？" @confirm="deletePost(item.id)">
                    <template #reference>
                      <el-button size="small" text type="danger">删除</el-button>
                    </template>
                  </el-popconfirm>
                </span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>班级挑战</template>
          <el-empty v-if="challenges.length === 0" description="暂无挑战" />
          <div v-else class="challenge-list">
            <div v-for="item in challenges" :key="item.id" class="challenge-item">
              <div class="challenge-title">{{ item.title }}</div>
              <div class="challenge-desc">{{ item.description }}</div>
              <div class="challenge-meta">截止：{{ item.deadline }} · 最佳：{{ item.bestScore ?? '-' }}</div>
              <div class="challenge-actions">
                <el-input-number v-model="scoreMap[item.id]" :min="0" :max="100" size="small" />
                <el-input v-model="commentMap[item.id]" size="small" placeholder="备注（可选）" />
                <el-button type="primary" size="small" @click="submitChallenge(item)">提交</el-button>
                <el-button size="small" @click="openRanking(item)">排行</el-button>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="postDialogVisible" title="发布帖子" width="500px">
      <el-form label-width="70px">
        <el-form-item label="标题">
          <el-input v-model="postForm.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="postForm.content" type="textarea" :rows="4" maxlength="1000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="postDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createPost">发布</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="challengeDialogVisible" title="发起挑战" width="520px">
      <el-form label-width="90px">
        <el-form-item label="挑战标题">
          <el-input v-model="challengeForm.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="挑战描述">
          <el-input v-model="challengeForm.description" type="textarea" :rows="4" maxlength="1000" />
        </el-form-item>
        <el-form-item label="截止日期">
          <el-date-picker v-model="challengeForm.deadline" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="challengeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createChallenge">发布</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑帖子" width="500px">
      <el-form label-width="70px">
        <el-form-item label="标题">
          <el-input v-model="editForm.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="editForm.content" type="textarea" :rows="4" maxlength="1000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEditPost">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rankingVisible" title="挑战排行榜" width="560px">
      <el-table :data="rankingList" border>
        <el-table-column type="index" label="排名" width="80" />
        <el-table-column prop="nickname" label="成员" />
        <el-table-column prop="bestScore" label="最佳分数" width="120" />
        <el-table-column prop="submitCount" label="提交次数" width="120" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  createClassChallengeApi,
  createClassPostApi,
  deleteClassPostApi,
  listClassChallengeRankingsApi,
  listClassChallengesApi,
  listClassPostsApi,
  submitClassChallengeApi,
  updateClassPostApi
} from '@/api/class-community'
import { useAuthStore } from '@/store/auth'

const authStore = useAuthStore()

const route = useRoute()
const router = useRouter()
const classId = route.params.id

const posts = ref([])
const challenges = ref([])
const scoreMap = ref({})
const commentMap = ref({})

const postDialogVisible = ref(false)
const editDialogVisible = ref(false)
const challengeDialogVisible = ref(false)
const rankingVisible = ref(false)
const rankingList = ref([])

const editingPostId = ref(null)

const postForm = reactive({
  title: '',
  content: ''
})

const editForm = reactive({
  title: '',
  content: ''
})

const challengeForm = reactive({
  title: '',
  description: '',
  deadline: ''
})

const loadPosts = async () => {
  try {
    const res = await listClassPostsApi(classId)
    posts.value = res.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载帖子失败')
  }
}

const loadChallenges = async () => {
  try {
    const res = await listClassChallengesApi(classId)
    challenges.value = res.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载挑战失败')
  }
}

const createPost = async () => {
  if (!postForm.title.trim() || !postForm.content.trim()) {
    ElMessage.warning('请填写标题和内容')
    return
  }
  try {
    await createClassPostApi(classId, {
      title: postForm.title.trim(),
      content: postForm.content.trim()
    })
    postDialogVisible.value = false
    postForm.title = ''
    postForm.content = ''
    ElMessage.success('发布成功')
    await loadPosts()
  } catch (error) {
    ElMessage.error(error.message || '发布失败')
  }
}

const editPost = (item) => {
  editingPostId.value = item.id
  editForm.title = item.title
  editForm.content = item.content
  editDialogVisible.value = true
}

const submitEditPost = async () => {
  if (!editForm.title.trim() || !editForm.content.trim()) {
    ElMessage.warning('请填写标题和内容')
    return
  }
  try {
    await updateClassPostApi(classId, editingPostId.value, {
      title: editForm.title.trim(),
      content: editForm.content.trim()
    })
    editDialogVisible.value = false
    ElMessage.success('更新成功')
    await loadPosts()
  } catch (error) {
    ElMessage.error(error.message || '更新失败')
  }
}

const deletePost = async (postId) => {
  try {
    await deleteClassPostApi(classId, postId)
    ElMessage.success('删除成功')
    await loadPosts()
  } catch (error) {
    ElMessage.error(error.message || '删除失败')
  }
}

const createChallenge = async () => {
  if (!challengeForm.title.trim() || !challengeForm.description.trim() || !challengeForm.deadline) {
    ElMessage.warning('请完整填写挑战信息')
    return
  }
  try {
    await createClassChallengeApi(classId, {
      title: challengeForm.title.trim(),
      description: challengeForm.description.trim(),
      deadline: challengeForm.deadline
    })
    challengeDialogVisible.value = false
    challengeForm.title = ''
    challengeForm.description = ''
    challengeForm.deadline = ''
    ElMessage.success('挑战发布成功')
    await loadChallenges()
  } catch (error) {
    ElMessage.error(error.message || '发布挑战失败')
  }
}

const submitChallenge = async (challenge) => {
  const score = scoreMap.value[challenge.id]
  if (score === undefined || score === null) {
    ElMessage.warning('请先输入分数')
    return
  }
  try {
    await submitClassChallengeApi(classId, challenge.id, {
      score,
      comment: commentMap.value[challenge.id] || ''
    })
    ElMessage.success('提交成功')
    await loadChallenges()
  } catch (error) {
    ElMessage.error(error.message || '提交失败')
  }
}

const openRanking = async (challenge) => {
  try {
    const res = await listClassChallengeRankingsApi(classId, challenge.id)
    rankingList.value = res.data || []
    rankingVisible.value = true
  } catch (error) {
    ElMessage.error(error.message || '加载排行失败')
  }
}

const startExercise = (config) => {
  if (!config) return
  router.push({
    path: '/student/exercise',
    query: {
      subjectId: config.subjectId,
      subjectName: config.subjectName,
      topic: config.topic || '',
      questionType: config.questionType || '',
      difficulty: config.difficulty || '',
      questionCount: config.questionCount || 10
    }
  })
}

onMounted(async () => {
  await loadPosts()
  await loadChallenges()
})
</script>

<style scoped>
.class-community {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.title {
  font-size: 18px;
  font-weight: 700;
  color: #1e1b4b;
}

.actions {
  display: flex;
  gap: 8px;
}

.post-list,
.challenge-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.post-item,
.challenge-item {
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 10px 12px;
}

.post-title,
.challenge-title {
  font-size: 14px;
  font-weight: 700;
  color: #1e1b4b;
}

.post-content,
.challenge-desc {
  margin-top: 6px;
  font-size: 13px;
  color: #475569;
  white-space: pre-wrap;
}

.exercise-config {
  margin-top: 10px;
  padding: 10px;
  background: #fffbeb;
  border-radius: 8px;
  border: 1px solid #fde68a;
}

.post-meta,
.challenge-meta {
  margin-top: 8px;
  font-size: 12px;
  color: #94a3b8;
}

.post-actions {
  margin-left: 8px;
}

.challenge-actions {
  margin-top: 8px;
  display: grid;
  grid-template-columns: 110px 1fr auto auto;
  gap: 8px;
}
</style>
