<template>
  <div class="auth-panel">
    <button class="back-home" @click="router.push('/')">
      <el-icon><Back /></el-icon>
      <span>返回首页</span>
    </button>

    <div class="auth-head">
      <h2>创建你的账号</h2>
      <p>注册即代表你已阅读并同意
        <button type="button" class="text-link" @click="openDoc('agreement')">《用户协议》</button>与
        <button type="button" class="text-link" @click="openDoc('privacy')">《隐私政策》</button>
      </p>
    </div>

    <el-form ref="ruleFormRef" :model="formData" :rules="rules" label-position="top" class="auth-form"
      @submit.prevent>
      <div class="form-row">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="formData.username" placeholder="字母/数字/下划线" size="large"
            autocomplete="username" />
        </el-form-item>
        <el-form-item label="昵称（选填）">
          <el-input v-model="formData.nickname" placeholder="希望我们怎么称呼你" size="large" maxlength="50" />
        </el-form-item>
      </div>

      <el-form-item label="邮箱" prop="email">
        <el-input v-model="formData.email" placeholder="用于登录与找回密码" size="large" autocomplete="email" />
      </el-form-item>

      <el-form-item label="设置密码" prop="password">
        <el-input v-model="formData.password" placeholder="8 位以上，建议字母 + 数字组合" type="password"
          show-password size="large" autocomplete="new-password" @input="formData.password = $event" />
        <div class="strength" v-if="formData.password">
          <div class="strength-bars">
            <span v-for="i in 3" :key="i" class="bar"
              :class="{ active: strength >= i, ['s' + strength]: strength >= i }"></span>
          </div>
          <span class="strength-text" :class="'s' + strength">{{ strengthLabel }}</span>
        </div>
      </el-form-item>

      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input v-model="formData.confirmPassword" placeholder="再输入一次" type="password" show-password
          size="large" autocomplete="new-password" @keyup.enter="submitForm" />
      </el-form-item>

      <el-form-item prop="agreed" class="agree-item">
        <el-checkbox v-model="formData.agreed" class="agree-box">
          <span class="agree-text">我已阅读并同意
            <button type="button" class="text-link" @click.stop="openDoc('agreement')">《用户协议》</button>和
            <button type="button" class="text-link" @click.stop="openDoc('privacy')">《隐私政策》</button>
          </span>
        </el-checkbox>
      </el-form-item>

      <el-button class="submit-btn" type="primary" size="large" :loading="loading" @click="submitForm">
        注册并开始
      </el-button>
    </el-form>

    <div class="auth-foot">
      已有账号？
      <router-link to="/auth/login" class="link">去登录</router-link>
    </div>

    <!-- 协议 / 隐私政策 -->
    <el-dialog v-model="docVisible" :title="docTitle" width="560px" append-to-body>
      <div class="doc-body">
        <template v-if="docType === 'agreement'">
          <h4>一、服务性质</h4>
          <p>「心屿」是一款心理健康辅助工具，提供 AI 陪伴对话、情绪记录与心理健康科普内容。本服务不能替代专业医疗诊断与治疗；如你正处于严重的心理危机中，请立即拨打全国心理援助热线 <b>12356</b> 或前往就近医院就诊。</p>
          <h4>二、账号规范</h4>
          <p>你应妥善保管账号与密码，并对账号下的全部行为负责。不得利用本服务从事违法违规活动，不得发布、传播侵害他人合法权益的内容。</p>
          <h4>三、服务的变更与中止</h4>
          <p>我们有权根据运营情况对服务内容进行调整、中断或终止，并尽可能提前以公告形式告知。若你违反本协议，我们有权视情况暂停或终止向你提供服务。</p>
          <h4>四、免责声明</h4>
          <p>AI 生成的回应由算法自动产生，仅供参考，不代表专业医疗意见。因依赖 AI 回应而做出的任何决定，由你自行承担相应责任。</p>
        </template>
        <template v-else>
          <h4>一、我们收集的信息</h4>
          <p>注册时收集用户名、邮箱；你使用服务时产生的对话记录、情绪日记及其中的情绪标签。以上信息仅用于提供与改进本服务。</p>
          <h4>二、信息的使用</h4>
          <p>你的对话内容仅用于生成本次陪伴回应与情绪分析，不会对外公开，不会用于广告投放，也不会出售给任何第三方。AI 服务商仅在为你生成回应的必要范围内处理相关内容。</p>
          <h4>三、信息的存储与保护</h4>
          <p>你的密码经不可逆加密后存储，任何人都无法查看明文。我们采取业界通行的安全技术保护你的数据；数据保存于本站服务器，你可随时联系管理员申请导出或删除。</p>
          <h4>四、你的权利</h4>
          <p>你有权随时查看、更正、删除自己的个人资料与记录；注销账号后，相关个人数据将被删除或匿名化处理。</p>
        </template>
      </div>
      <template #footer>
        <el-button @click="docVisible = false">关闭</el-button>
        <el-button type="primary" @click="agreeAndClose">我已阅读并同意</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back } from '@element-plus/icons-vue'
import { register } from '@/api/admin'

const router = useRouter()
const route = useRoute()

const ruleFormRef = ref(null)
const loading = ref(false)

const formData = reactive({
  username: '',
  email: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  agreed: false
})

const validateConfirm = (rule, value, callback) => {
  if (value !== formData.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const rules = reactive({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '长度在 3 到 50 个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, message: '密码至少 8 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ],
  agreed: [
    { validator: (rule, value, callback) => value ? callback() : callback(new Error('请先阅读并同意用户协议与隐私政策')), trigger: 'change' }
  ]
})

// ---- 密码强度：0 无 / 1 弱 / 2 中 / 3 强 ----
const strength = computed(() => {
  const p = formData.password || ''
  if (!p) return 0
  let s = 0
  if (p.length >= 8) s++
  if (/[a-zA-Z]/.test(p) && /\d/.test(p)) s++
  if ((/[^a-zA-Z0-9]/.test(p) && /[a-zA-Z\d]/.test(p)) || p.length >= 14) s++
  return Math.max(1, s)
})
const strengthLabel = computed(() => ['弱', '弱', '中', '强'][strength.value])

// ---- 协议文档 ----
const docVisible = ref(false)
const docType = ref('agreement')
const docTitle = computed(() => docType.value === 'agreement' ? '用户协议' : '隐私政策')
const openDoc = (type) => {
  docType.value = type
  docVisible.value = true
}
const agreeAndClose = () => {
  formData.agreed = true
  ruleFormRef.value?.clearValidate('agreed')
  docVisible.value = false
}

const submitForm = () => {
  ruleFormRef.value?.validate(async (valid) => {
    if (!valid || loading.value) return
    loading.value = true
    try {
      // 手机号不在表单里（选填字段留空时不要发送空字符串，否则后端格式校验会报错）
      const { phone, ...rest } = formData
      const payload = phone ? { ...rest, phone } : { ...rest, phone: undefined }
      await register({ ...payload, userType: 1 })
      ElMessage.success('注册成功，请登录')
      router.push({ path: '/auth/login', query: route.query })
    } catch {
      // 错误提示由请求层统一处理（用户名已存在、邮箱已存在等）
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
  margin-bottom: 20px;
  transition: color 0.18s;
}

.back-home:hover {
  color: var(--brand-600);
}

.auth-head {
  margin-bottom: 22px;
}

.auth-head h2 {
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.3px;
  margin-bottom: 8px;
}

.auth-head p {
  font-size: 12.5px;
  color: var(--text-secondary);
}

.text-link {
  border: none;
  background: none;
  padding: 0;
  font: inherit;
  color: var(--brand-600);
  cursor: pointer;
}

.text-link:hover {
  text-decoration: underline;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.auth-form :deep(.el-form-item__label) {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-regular);
  padding-bottom: 5px;
}

.auth-form :deep(.el-form-item) {
  margin-bottom: 15px;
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

/* 密码强度 */
.strength {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 7px;
  width: 100%;
}

.strength-bars {
  display: flex;
  gap: 5px;
  flex: 1;
}

.bar {
  height: 4px;
  flex: 1;
  border-radius: 99px;
  background: var(--border-color);
  transition: background 0.2s;
}

.bar.active.s1 { background: #f56c6c; }
.bar.active.s2 { background: #e6a23c; }
.bar.active.s3 { background: var(--brand-500); }

.strength-text {
  font-size: 11.5px;
  color: var(--text-placeholder);
  flex-shrink: 0;
}

.strength-text.s1 { color: #f56c6c; }
.strength-text.s2 { color: #e6a23c; }
.strength-text.s3 { color: var(--brand-600); }

/* 协议勾选 */
.agree-item {
  margin-bottom: 6px;
}

.agree-item :deep(.el-checkbox__height) {
  height: auto;
}

.agree-box {
  height: auto;
  align-items: flex-start;
}

.agree-text {
  font-size: 12.5px;
  color: var(--text-secondary);
  line-height: 1.6;
  white-space: normal;
}

.submit-btn {
  width: 100%;
  height: 48px;
  margin-top: 8px;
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
  margin-top: 20px;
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

/* 协议弹窗排版 */
.doc-body {
  max-height: 55vh;
  overflow-y: auto;
  font-size: 13px;
  line-height: 1.9;
  color: var(--text-regular);
}

.doc-body h4 {
  margin: 14px 0 4px;
  font-size: 13.5px;
  color: var(--text-primary);
}

.doc-body h4:first-child {
  margin-top: 0;
}

.doc-body p {
  margin: 0;
}

@media (max-width: 600px) {
  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
