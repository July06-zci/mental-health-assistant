<template>
  <div class="profile">
    <div class="profile-scroll">
      <!-- 顶部资料卡 -->
      <div class="hero-card">
        <div class="hero-bg"></div>
        <div class="hero-content">
          <el-upload class="avatar-upload" :http-request="uploadAvatar" :before-upload="beforeAvatarUpload"
            :show-file-list="false" accept="image/*" :disabled="uploadingAvatar">
            <div class="big-avatar">
              <img :src="auth.avatarUrl" :alt="auth.displayName" />
              <div class="avatar-mask">
                <el-icon><Camera /></el-icon>
                <span>{{ uploadingAvatar ? '上传中' : '更换头像' }}</span>
              </div>
            </div>
          </el-upload>
          <div class="hero-info">
            <h1>{{ auth.displayName }}</h1>
            <p class="hero-sub">
              <span>@{{ info.username }}</span>
              <span class="sep">·</span>
              <span>{{ info.userTypeDisplayName || '普通用户' }}</span>
              <span class="sep">·</span>
              <span>{{ joinDays }}</span>
            </p>
            <button v-if="info.avatar" type="button" class="reset-avatar-btn" @click="resetAvatar">
              恢复默认头像
            </button>
          </div>
          <div class="hero-stats">
            <div class="hs" v-for="s in heroStats" :key="s.label">
              <b>{{ s.value }}</b>
              <span>{{ s.label }}</span>
            </div>
          </div>
        </div>
      </div>

      <div class="layout">
        <!-- 左：设置 -->
        <div class="card settings">
          <div class="tabs">
            <button v-for="t in tabs" :key="t.key" class="tab" :class="{ active: activeTab === t.key }"
              @click="activeTab = t.key">
              {{ t.label }}
            </button>
          </div>

          <!-- 基本资料 -->
          <div v-if="activeTab === 'info'" class="pane">
            <el-form label-position="top" :model="form" class="p-form">
              <div class="form-row">
                <el-form-item label="用户名">
                  <el-input :model-value="info.username" disabled />
                </el-form-item>
                <el-form-item label="昵称">
                  <el-input v-model="form.nickname" placeholder="希望我们怎么称呼你" maxlength="50" />
                </el-form-item>
              </div>
              <el-form-item label="邮箱">
                <el-input v-model="form.email" placeholder="用于登录与找回密码" />
              </el-form-item>
              <div class="form-row">
                <el-form-item label="手机号">
                  <el-input v-model="form.phone" placeholder="选填" maxlength="11" />
                </el-form-item>
                <el-form-item label="性别">
                  <el-select v-model="form.gender" placeholder="选填" clearable style="width: 100%">
                    <el-option label="男" :value="1" />
                    <el-option label="女" :value="2" />
                    <el-option label="不便透露" :value="0" />
                  </el-select>
                </el-form-item>
              </div>
              <el-form-item label="生日">
                <el-date-picker v-model="form.birthday" type="date" placeholder="选填" value-format="YYYY-MM-DD"
                  style="width: 100%" />
              </el-form-item>
              <div class="form-actions">
                <el-button type="primary" round :loading="savingInfo" @click="saveInfo">保存修改</el-button>
              </div>
            </el-form>
          </div>

          <!-- 修改密码 -->
          <div v-if="activeTab === 'password'" class="pane">
            <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-position="top" class="p-form">
              <el-form-item label="当前密码" prop="oldPassword">
                <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入当前密码" />
              </el-form-item>
              <el-form-item label="新密码" prop="newPassword">
                <el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" />
              </el-form-item>
              <el-form-item label="确认新密码" prop="confirmPassword">
                <el-input v-model="pwd.confirmPassword" type="password" show-password placeholder="再输入一次" />
              </el-form-item>
              <div class="form-actions">
                <el-button type="primary" round :loading="savingPwd" @click="savePwd">修改密码</el-button>
              </div>
            </el-form>
          </div>

          <!-- 账号安全 / 说明 -->
          <div v-if="activeTab === 'account'" class="pane account-pane">
            <div class="acc-item" v-for="a in accountItems" :key="a.label">
              <div class="acc-icon">
                <el-icon><component :is="a.icon" /></el-icon>
              </div>
              <div class="acc-body">
                <div class="acc-label">{{ a.label }}</div>
                <div class="acc-value">{{ a.value }}</div>
              </div>
            </div>
            <div class="danger-zone">
              <div>
                <b>退出登录</b>
                <p>退出后需要重新输入账号密码</p>
              </div>
              <el-button round @click="doLogout">退出登录</el-button>
            </div>
          </div>
        </div>

        <!-- 右：最近活动 -->
        <div class="side">
          <div class="card">
            <div class="card-head">
              <h3>最近的对话</h3>
              <router-link to="/consultation" class="more-link">全部</router-link>
            </div>
            <div v-if="sessions.length === 0" class="empty-small">还没有对话，去聊聊吧</div>
            <div v-else class="recent-list">
              <div v-for="s in sessions.slice(0, 5)" :key="s.id" class="recent-item"
                @click="router.push(`/consultation/session_${s.id}`)">
                <div class="ri-title">{{ s.sessionTitle || '未命名对话' }}</div>
                <div class="ri-meta">{{ formatTime(s.lastMessageTime || s.startedAt) }} · {{ s.messageCount }} 条</div>
              </div>
            </div>
          </div>

          <div class="card">
            <div class="card-head">
              <h3>心情记录</h3>
              <router-link to="/emotion-diary" class="more-link">去记录</router-link>
            </div>
            <div v-if="diaries.length === 0" class="empty-small">还没有记录</div>
            <div v-else class="mini-chart" ref="miniRef"></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Camera } from '@element-plus/icons-vue'
import { updateProfile, updatePassword, mySessions, myEmotionDiaries } from '@/api/user'
import { logout as logoutApi, uploadFile } from '@/api/admin'
import { useAuthStore } from '@/stores/auth'
import { formatTime } from '@/utils/markdown'

const router = useRouter()
const auth = useAuthStore()

const tabs = [
  { key: 'info', label: '基本资料' },
  { key: 'password', label: '修改密码' },
  { key: 'account', label: '账号信息' }
]
const activeTab = ref('info')

const info = computed(() => auth.userInfo || {})

const form = reactive({
  nickname: '',
  email: '',
  phone: '',
  gender: null,
  birthday: null
})

const pwdRef = ref(null)
const pwd = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => (value !== pwd.newPassword ? cb(new Error('两次输入不一致')) : cb()),
      trigger: 'blur'
    }
  ]
}

const savingInfo = ref(false)
const savingPwd = ref(false)

// ---------- 头像上传 ----------
const uploadingAvatar = ref(false)

const beforeAvatarUpload = (file) => {
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return false
  }
  if (file.size / 1024 / 1024 >= 5) {
    ElMessage.warning('头像图片不能超过 5MB')
    return false
  }
  return true
}

const uploadAvatar = async ({ file }) => {
  uploadingAvatar.value = true
  try {
    // 1. 上传图片文件
    const res = await uploadFile(file, { businessType: 'AVATAR', businessField: 'avatar' })
    // 2. 把返回的相对路径写入个人资料
    const updated = await updateProfile({ avatar: res.filePath })
    // 3. 同步登录态，全站头像立即刷新
    auth.setUser(updated)
    ElMessage.success('头像已更新')
  } catch {
    /* 错误由请求层统一提示 */
  } finally {
    uploadingAvatar.value = false
  }
}

const resetAvatar = async () => {
  try {
    const updated = await updateProfile({ avatar: '' })
    auth.setUser(updated)
    ElMessage.success('已恢复默认头像')
  } catch {
    /* 已提示 */
  }
}

const sessions = ref([])
const diaries = ref([])
const miniRef = ref(null)
let miniChart = null

const joinDays = computed(() => {
  const created = info.value.createdAt
  if (!created) return '刚刚加入'
  const d = new Date(String(created).replace(' ', 'T'))
  const days = Math.max(1, Math.ceil((Date.now() - d.getTime()) / 86400000))
  return `加入 ${days} 天`
})

const heroStats = computed(() => [
  { label: '对话', value: sessions.value.length },
  { label: '心情记录', value: diaries.value.length },
  {
    label: '平均心情',
    value: diaries.value.length
      ? Math.round((diaries.value.reduce((s, d) => s + (d.moodScore || 0), 0) / diaries.value.length) * 10) + '/100'
      : '--'
  }
])

const accountItems = computed(() => [
  { label: '账号 ID', value: info.value.id ?? '-', icon: 'Postcard' },
  { label: '注册邮箱', value: info.value.email || '未设置', icon: 'Message' },
  { label: '注册时间', value: info.value.createdAt || '-', icon: 'Clock' },
  { label: '账号状态', value: info.value.statusDisplayName || '正常', icon: 'CircleCheck' }
])

const fillForm = () => {
  const u = info.value
  form.nickname = u.nickname || ''
  form.email = u.email || ''
  form.phone = u.phone || ''
  form.gender = u.gender ?? null
  form.birthday = u.birthday || null
}

const saveInfo = async () => {
  if (form.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) {
    ElMessage.warning('邮箱格式好像不太对')
    return
  }
  savingInfo.value = true
  try {
    const updated = await updateProfile({
      nickname: form.nickname,
      email: form.email,
      phone: form.phone || '',
      gender: form.gender,
      birthday: form.birthday
    })
    auth.setUser(updated)
    fillForm()
    ElMessage.success('资料已更新')
  } catch {
    /* 已提示 */
  } finally {
    savingInfo.value = false
  }
}

const savePwd = () => {
  pwdRef.value?.validate(async (valid) => {
    if (!valid) return
    savingPwd.value = true
    try {
      await updatePassword({ ...pwd })
      ElMessage.success('密码已修改，请用新密码重新登录')
      setTimeout(() => {
        auth.clear()
        router.push('/auth/login')
      }, 900)
    } catch {
      /* 已提示 */
    } finally {
      savingPwd.value = false
    }
  })
}

const doLogout = async () => {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await logoutApi()
  } catch {
    /* ignore */
  }
  auth.clear()
  router.push('/')
}

const renderMini = () => {
  if (!miniRef.value) return
  if (!miniChart) miniChart = echarts.init(miniRef.value)
  const items = [...diaries.value].slice(0, 14).reverse()
  miniChart.setOption({
    grid: { left: 2, right: 6, top: 12, bottom: 2, containLabel: false },
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(31,35,51,0.9)', borderWidth: 0, textStyle: { color: '#fff', fontSize: 11 } },
    xAxis: { type: 'category', show: false, data: items.map((d) => d.diaryDate) },
    yAxis: { type: 'value', min: 0, max: 10, show: false },
    series: [
      {
        type: 'line',
        smooth: 0.4,
        data: items.map((d) => d.moodScore),
        symbol: 'circle',
        symbolSize: 4,
        lineStyle: { width: 2, color: '#5b9a72' },
        itemStyle: { color: '#5b9a72' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(91,154,114,0.28)' },
            { offset: 1, color: 'rgba(91,154,114,0.02)' }
          ])
        }
      }
    ]
  })
}

const onResize = () => miniChart?.resize()

onMounted(async () => {
  await auth.refresh()
  fillForm()
  try {
    sessions.value = (await mySessions(20)) || []
  } catch {
    sessions.value = []
  }
  try {
    diaries.value = (await myEmotionDiaries()) || []
  } catch {
    diaries.value = []
  }
  await nextTick()
  if (diaries.value.length) renderMini()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  miniChart?.dispose()
})
</script>

<style scoped>
.profile {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--bg-page);
}

.profile-scroll {
  max-width: 1060px;
  margin: 0 auto;
  padding: 26px 24px 48px;
}

/* ---------- 顶部卡片 ---------- */
.hero-card {
  position: relative;
  border-radius: var(--radius-xl);
  overflow: hidden;
  margin-bottom: 18px;
  background: #fff;
  border: 1px solid var(--border-color);
  box-shadow: var(--shadow-sm);
}

.hero-bg {
  height: 96px;
  background: linear-gradient(120deg, #7db38f 0%, #9cc4a8 50%, #c8e0cf 100%);
  position: relative;
}

.hero-bg::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 78% 30%, rgba(255, 255, 255, 0.34) 0%, transparent 55%);
}

.hero-content {
  display: flex;
  align-items: flex-end;
  gap: 18px;
  padding: 0 26px 22px;
  margin-top: -34px;
  position: relative;
  flex-wrap: wrap;
}

.big-avatar {
  width: 74px;
  height: 74px;
  border-radius: 22px;
  background: #fff;
  border: 3px solid #fff;
  box-shadow: 0 8px 22px rgba(91, 154, 114, 0.22);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  font-weight: 800;
  color: var(--brand-600);
  background-image: var(--brand-gradient-soft);
  flex-shrink: 0;
  position: relative;
  overflow: hidden;
  cursor: pointer;
}

.big-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.avatar-mask {
  position: absolute;
  inset: 0;
  background: rgba(31, 43, 36, 0.45);
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  font-size: 10.5px;
  opacity: 0;
  transition: opacity 0.18s;
}

.avatar-mask .el-icon {
  font-size: 16px;
}

.avatar-upload:hover .avatar-mask {
  opacity: 1;
}

.reset-avatar-btn {
  margin-top: 6px;
  border: none;
  background: none;
  padding: 0;
  font: inherit;
  font-size: 11.5px;
  color: var(--text-placeholder);
  cursor: pointer;
}

.reset-avatar-btn:hover {
  color: var(--brand-600);
}

.hero-info {
  flex: 1;
  min-width: 180px;
  padding-bottom: 2px;
}

.hero-info h1 {
  font-size: 21px;
  font-weight: 780;
  margin-bottom: 5px;
}

.hero-sub {
  font-size: 12.5px;
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.sep {
  opacity: 0.45;
}

.hero-stats {
  display: flex;
  gap: 26px;
  padding-bottom: 3px;
}

.hs {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.hs b {
  font-size: 17px;
  font-weight: 780;
  color: var(--text-primary);
  line-height: 1.2;
}

.hs span {
  font-size: 11px;
  color: var(--text-placeholder);
}

/* ---------- 布局 ---------- */
.layout {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 0.8fr);
  gap: 16px;
  align-items: start;
}

.card {
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  padding: 20px 22px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.card-head h3 {
  font-size: 14px;
  font-weight: 700;
}

.more-link {
  font-size: 12px;
  color: var(--brand-500);
  text-decoration: none;
}

/* ---------- Tabs ---------- */
.tabs {
  display: flex;
  gap: 4px;
  border-bottom: 1px solid var(--border-light);
  margin: -4px -22px 20px;
  padding: 0 16px;
}

.tab {
  position: relative;
  padding: 12px 14px;
  border: none;
  background: transparent;
  color: var(--text-secondary);
  font-size: 13.5px;
  font-family: inherit;
  cursor: pointer;
  transition: color 0.18s;
}

.tab:hover {
  color: var(--brand-600);
}

.tab.active {
  color: var(--brand-600);
  font-weight: 650;
}

.tab.active::after {
  content: '';
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: -1px;
  height: 2.5px;
  border-radius: 3px;
  background: var(--brand-gradient);
}

.pane {
  padding-top: 2px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.p-form :deep(.el-form-item__label) {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-regular);
  padding-bottom: 5px;
}

.p-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.form-actions {
  padding-top: 6px;
}

/* ---------- 账号信息 ---------- */
.account-pane {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.acc-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 11px;
  background: #f6faf7;
  border: 1px solid var(--border-light);
}

.acc-icon {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: var(--brand-100);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.acc-label {
  font-size: 11.5px;
  color: var(--text-placeholder);
}

.acc-value {
  font-size: 13px;
  color: var(--text-primary);
  font-weight: 500;
}

.danger-zone {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 10px;
  padding: 14px 16px;
  border-radius: 11px;
  background: #fffafa;
  border: 1px solid #f6e6e6;
}

.danger-zone b {
  font-size: 13px;
  color: var(--text-primary);
}

.danger-zone p {
  font-size: 11.5px;
  color: var(--text-placeholder);
  margin-top: 2px;
}

/* ---------- 右侧 ---------- */
.side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.recent-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.recent-item {
  padding: 9px 10px;
  border-radius: 9px;
  cursor: pointer;
  transition: background 0.18s;
}

.recent-item:hover {
  background: #f6f7fc;
}

.ri-title {
  font-size: 12.5px;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ri-meta {
  font-size: 11px;
  color: var(--text-placeholder);
  margin-top: 2px;
}

.empty-small {
  font-size: 12.5px;
  color: var(--text-placeholder);
  padding: 16px 0;
  text-align: center;
}

.mini-chart {
  height: 110px;
  width: 100%;
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }
  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }
  .profile-scroll {
    padding: 16px 14px 40px;
  }
  .hero-stats {
    width: 100%;
    justify-content: space-between;
    padding-top: 8px;
  }
  .hs {
    align-items: flex-start;
  }
}
</style>
