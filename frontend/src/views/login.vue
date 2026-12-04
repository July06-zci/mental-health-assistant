<template>
  <div class="auth-panel">
    <button class="back-home" @click="router.push('/')">
      <el-icon><Back /></el-icon>
      <span>返回首页</span>
    </button>

    <div class="auth-head">
      <h2>欢迎回来</h2>
      <p>继续你上次没有说完的话</p>
    </div>

    <el-form ref="ruleFormRef" :model="formData" :rules="rules" label-position="top" class="auth-form"
      @submit.prevent>
      <el-form-item label="用户名或邮箱" prop="username">
        <el-input v-model="formData.username" placeholder="请输入用户名或邮箱" size="large" :prefix-icon="User"
          autocomplete="username" @keyup.enter="submitForm" />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input v-model="formData.password" placeholder="请输入密码" type="password" show-password size="large"
          :prefix-icon="Lock" autocomplete="current-password" @keyup.enter="submitForm" />
        <div class="pwd-extra">
          <el-button type="primary" link class="forgot-btn" @click="forgotVisible = true">忘记密码？</el-button>
        </div>
      </el-form-item>

      <el-button class="submit-btn" type="primary" size="large" :loading="loading" @click="submitForm">
        登 录
      </el-button>
    </el-form>

    <div class="auth-foot">
      还没有账户？
      <router-link :to="{ path: '/auth/register', query: route.query }" class="link">立即注册</router-link>
    </div>

    <!-- 找回密码 -->
    <el-dialog v-model="forgotVisible" title="找回密码" width="420px" append-to-body>
      <div class="forgot-body">
        <p>本站暂不支持自助找回密码，你可以：</p>
        <p>1. 使用<strong>注册邮箱</strong>联系站点管理员，验证身份后由管理员重置；</p>
        <p>2. 重置成功后，请尽快在「个人中心 - 修改密码」中设置新密码。</p>
      </div>
      <template #footer>
        <el-button type="primary" @click="forgotVisible = false">我知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, User, Lock } from '@element-plus/icons-vue'
import { login } from '@/api/admin'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const ruleFormRef = ref(null)
const loading = ref(false)
const forgotVisible = ref(false)

const formData = reactive({
  username: '',
  password: ''
})

const rules = reactive({
  username: [{ required: true, message: '请输入用户名或邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
})

const submitForm = () => {
  ruleFormRef.value?.validate(async (valid) => {
    if (!valid || loading.value) return
    loading.value = true
    try {
      const data = await login({ username: formData.username.trim(), password: formData.password })
      if (!data?.token) {
        ElMessage.error('登录失败，请检查账号密码')
        return
      }
      auth.setAuth(data)
      ElMessage.success(`欢迎回来，${data.userInfo?.displayName || data.userInfo?.username || ''}`)

      // 管理员判定：userType / roleType / 管理员账号名，任一命中即视为管理员
      // （后端字段若有调整，也不会再把管理员送到前台首页）
      const isAdminAccount =
        Number(data.userInfo?.userType) === 2 ||
        String(data.roleType) === '2' ||
        formData.username.trim().toLowerCase() === 'xinyu'

      // 补齐本地登录信息里的管理员标识，避免路由守卫按普通用户处理而拦回首页
      if (isAdminAccount && data.userInfo) {
        auth.setUser({ ...data.userInfo, userType: 2 })
      }

      const redirect = route.query.redirect
      if (isAdminAccount) {
        router.replace('/back/dashboard')
      } else {
        router.replace(redirect || '/')
      }
    } catch {
      // 错误提示由请求层统一处理
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.auth-panel {
  width: 100%;
  padding: 8px 4px;
}

.back-home {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: none;
  background: transparent;
  color: var(--text-placeholder);
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  padding: 6px 0;
  margin-bottom: 24px;
  transition: color 0.18s;
}

.back-home:hover {
  color: var(--brand-600);
}

.auth-head {
  margin-bottom: 24px;
}

.auth-head h2 {
  font-size: 27px;
  font-weight: 800;
  letter-spacing: -0.3px;
  margin-bottom: 8px;
}

.auth-head p {
  font-size: 13.5px;
  color: var(--text-secondary);
}

.auth-form :deep(.el-form-item__label) {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-regular);
  padding-bottom: 6px;
}

.auth-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.auth-form :deep(.el-input__wrapper) {
  border-radius: 11px;
  padding: 2px 14px;
  box-shadow: 0 0 0 1px var(--border-color) inset;
  transition: box-shadow 0.18s;
}

.auth-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #d8dceb inset;
}

.auth-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1.5px var(--brand-400) inset;
}

.pwd-extra {
  display: flex;
  justify-content: flex-end;
  width: 100%;
  margin-top: 6px;
}

.forgot-btn {
  font-size: 12px;
  padding: 0;
  height: auto;
}

.submit-btn {
  width: 100%;
  height: 48px;
  margin-top: 10px;
  border: none;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 650;
  letter-spacing: 1px;
  background: var(--brand-gradient);
  box-shadow: 0 8px 22px rgba(125, 179, 143, 0.32);
  transition: transform 0.18s, box-shadow 0.18s;
}

.submit-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 12px 28px rgba(125, 179, 143, 0.4);
  background: var(--brand-gradient);
}

.auth-foot {
  margin-top: 22px;
  text-align: center;
  font-size: 13px;
  color: var(--text-secondary);
}

.link {
  color: var(--brand-600);
  font-weight: 600;
  text-decoration: none;
  margin-left: 3px;
}

.link:hover {
  text-decoration: underline;
}

.forgot-body {
  font-size: 13px;
  line-height: 2;
  color: var(--text-regular);
}

.forgot-body p {
  margin: 0;
}
</style>
