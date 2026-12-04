<template>
  <div class="consultation">
    <!-- ============ 左侧：悬浮工具条 + 历史会话面板 ============ -->
    <aside class="rail">
      <div class="rail-pill">
        <button class="rail-btn" @click="collapsed = !collapsed"
          :title="collapsed ? '展开历史' : '收起历史'">
          <el-icon><component :is="collapsed ? 'Expand' : 'Fold'" /></el-icon>
        </button>
        <button class="rail-btn" @click="newChat" title="新对话">
          <el-icon><Plus /></el-icon>
        </button>
      </div>
    </aside>

    <aside class="history" :class="{ collapsed }">
      <div class="history-list" v-if="!collapsed">
        <div class="history-label">最近的对话</div>

        <div v-if="loadingSessions" class="history-skeleton">
          <div v-for="i in 4" :key="i" class="sk-line"></div>
        </div>

        <div v-else-if="sessions.length === 0" class="history-empty">
          <p>还没有对话记录</p>
          <span>想说什么都可以，从第一句开始</span>
        </div>

        <div v-else class="history-items">
          <div v-for="s in sessions" :key="s.id" class="history-item" :class="{ active: String(s.id) === String(sessionId) }"
            @click="openSession(s)">
            <div class="hi-main">
              <div class="hi-title">{{ s.sessionTitle || '未命名对话' }}</div>
              <div class="hi-meta">
                <span>{{ formatTime(s.lastMessageTime || s.startedAt) }}</span>
                <span class="hi-dot">·</span>
                <span>{{ s.messageCount || 0 }} 条</span>
              </div>
            </div>
            <button class="hi-del" title="删除对话" @click.stop="removeSession(s)">
              <el-icon><Delete /></el-icon>
            </button>
          </div>
        </div>
      </div>

      <!-- <div class="history-foot" v-if="!collapsed">
        <div class="tip-card">
          <span class="tip-emoji">🌿</span>
          <p>AI 陪伴不能替代专业心理咨询。若情绪持续低落，请联系学校心理中心或拨打 <b>12356</b>。</p>
        </div>
      </div> -->
    </aside>

    <!-- ============ 右侧：对话主体 ============ -->
    <section class="main">
      <!-- 未开始：欢迎区 -->
      <div v-if="!started" class="welcome">
        <div class="welcome-inner">
          <h1 class="welcome-title">{{ greeting }}</h1>
          <p class="welcome-sub">{{ subGreeting }}</p>

          <div class="composer big" :class="{ focused: firstFocus }">
            <textarea ref="firstInputRef" v-model="firstMessage" rows="3" maxlength="2000"
              placeholder="把此刻最想说的那句话写下来，不用组织语言……" @focus="firstFocus = true"
              @blur="firstFocus = false" @keydown.enter.exact.prevent="startChat"></textarea>
            <div class="composer-bar">
              <!-- <span class="counter">{{ firstMessage.length }}/2000</span> -->
              <button class="send" :disabled="!firstMessage.trim() || starting" @click="startChat">
                <span v-if="starting" class="spinner"></span>
                <template v-else>
                 
                  <el-icon><Promotion /></el-icon>
                </template>
              </button>
            </div>
          </div>
          <p class="welcome-tip">按 Enter 发送，Shift + Enter 换行</p>
        </div>
      </div>

      <!-- 对话中 -->
      <div v-else class="chat">
        <div class="messages" ref="listRef" @scroll="onScroll">
          <div class="messages-inner">
            <div v-if="loadingMessages" class="loading-wrap">
              <div class="spinner dark"></div>
              <span>正在加载对话…</span>
            </div>

            <template v-for="(msg, index) in messages" :key="msg.key">
              <!-- 时间分隔 -->
              <div v-if="msg.time && showTime(index)" class="time-divider">{{ formatTime(msg.time) }}</div>

              <div class="row" :class="msg.role">
                <div class="avatar" :class="msg.role">
                  <img :src="msg.role === 'ai' ? brandLogo : auth.avatarUrl" alt="头像" />
                </div>

                <div class="bubble-wrap">
                  <div v-if="msg.role === 'ai'" class="bubble ai" :class="{ error: msg.error }">
                    <div v-if="!msg.content && msg.pending" class="thinking">
                      <span></span><span></span><span></span>
                    </div>
                    <div v-else class="markdown" v-html="renderMarkdown(msg.content)"></div>
                    <span v-if="msg.pending && msg.content" class="caret"></span>
                  </div>

                  <div v-else class="bubble user">{{ msg.content }}</div>

                  <!-- 消息操作条 -->
                  <div class="msg-actions" v-if="msg.role === 'ai' && msg.content && !msg.pending">
                    <button class="mini-btn" @click="copyText(msg.content)">
                      <el-icon><CopyDocument /></el-icon> 复制
                    </button>
                    <button v-if="msg.error" class="mini-btn warn" @click="retry(index)">
                      <el-icon><RefreshRight /></el-icon> 重新生成
                    </button>
                  </div>
                </div>
              </div>
            </template>
          </div>
        </div>

        <!-- 底部输入 -->
        <div class="composer-wrap">
          <div class="composer" :class="{ focused: inputFocus }">
            <textarea ref="inputRef" v-model="input" rows="1" maxlength="2000"
              placeholder="继续说说，或者问点别的……" @focus="inputFocus = true"
              @blur="inputFocus = false" @input="autoGrow" @keydown.enter.exact.prevent="sendMessage"></textarea>
            <div class="composer-bar compact">
              <span class="hint">
                <el-icon><InfoFilled /></el-icon>
                AI 不是医生，只能提供陪伴和梳理
              </span>
              <div class="bar-right">
                <button v-if="streaming" class="stop" @click="stopStreaming">
                  <span class="stop-square"></span> 停止
                </button>
                <button v-else class="send" :disabled="!input.trim()" @click="sendMessage">
                  <el-icon><Promotion /></el-icon>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Delete, InfoFilled, Plus, Promotion, CopyDocument, RefreshRight
} from '@element-plus/icons-vue'
import {
  startSession, streamChat, mySessions, sessionMessages, deleteSession
} from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { renderMarkdown, formatTime } from '@/utils/markdown'

// 品牌图标（AI 头像）
const brandLogo = new URL('@/assets/img/logo-xinyu-core.jpg', import.meta.url).href

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

// ---------------- 状态 ----------------
const collapsed = ref(true) // 进入页面时历史面板默认收起，点左侧工具条展开
const sessions = ref([])
const loadingSessions = ref(false)
const sessionId = ref('')
const started = ref(false)
const loadingMessages = ref(false)
const messages = ref([])
const input = ref('')
const firstMessage = ref('')
const starting = ref(false)
const streaming = ref(false)
const firstFocus = ref(false)
const inputFocus = ref(false)
const listRef = ref(null)
const firstInputRef = ref(null)
const inputRef = ref(null)
let streamHandle = null
let autoScroll = true

// ---------------- 欢迎文案 ----------------
const greetingPool = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return { title: '这么晚还没睡吗？', sub: '如果心里有事放不下，可以说出来，我陪着你。' }
  if (hour < 11) return { title: '早上好，今天感觉怎么样？', sub: '不管是想聊聊，还是只想发会儿呆，我都在。' }
  if (hour < 14) return { title: '中午好，先喘口气吧', sub: '忙了一上午，有没有什么想放下一下的？' }
  if (hour < 19) return { title: '下午好，今天过得还顺利吗？', sub: '有些情绪说不清也没关系，慢慢讲就好。' }
  return { title: '今天，心情怎么样？', sub: '这里是只属于你的空间，说什么都可以，不会有人评判你。' }
})

const greeting = computed(() => greetingPool.value.title)
const subGreeting = computed(() => greetingPool.value.sub)

// ---------------- 会话列表 ----------------
const loadSessions = async () => {
  loadingSessions.value = true
  try {
    sessions.value = (await mySessions(60)) || []
  } catch {
    sessions.value = []
  } finally {
    loadingSessions.value = false
  }
}

const newChat = () => {
  if (streaming.value) stopStreaming()
  sessionId.value = ''
  started.value = false
  messages.value = []
  input.value = ''
  firstMessage.value = ''
  if (route.params.sessionId) router.replace('/consultation')
  nextTick(() => firstInputRef.value?.focus())
}

// ---------------- 启动新会话 ----------------
const startChat = async () => {
  const content = firstMessage.value.trim()
  if (!content) {
    ElMessage.warning('说点什么再开始吧')
    return
  }
  if (starting.value) return

  starting.value = true
  try {
    const res = await startSession({
      sessionTitle: content.slice(0, 24),
      initialMessage: content
    })

    sessionId.value = res?.sessionId || ''
    started.value = true
    messages.value = [
      { key: 'u-' + Date.now(), role: 'user', content, time: new Date().toISOString() },
      { key: 'a-' + Date.now(), role: 'ai', content: '', pending: true, time: new Date().toISOString() }
    ]
    firstMessage.value = ''
    scrollToBottom(true)

    if (sessionId.value) router.replace(`/consultation/${sessionId.value}`)

    // 开场白已由后端生成并落库，这里直接取回来展示
    await loadMessages(sessionId.value, { silent: true, keepIfEmpty: true })
    syncSessionTitle(content)
    loadSessions()
  } catch (e) {
    // 错误提示由请求层统一处理
    started.value = messages.value.length > 0
  } finally {
    starting.value = false
  }
}

// 会话标题：本地先更新，避免侧栏跳一下
const syncSessionTitle = (title) => {
  const id = sessionId.value?.replace('session_', '')
  const found = sessions.value.find((s) => String(s.id) === String(id))
  if (found) found.sessionTitle = title.slice(0, 24)
  else loadSessions()
}

// ---------------- 打开历史会话 ----------------
const openSession = async (s) => {
  if (streaming.value) stopStreaming()
  started.value = true
  loadingMessages.value = true
  sessionId.value = 'session_' + s.id
  messages.value = []
  router.replace(`/consultation/session_${s.id}`)
  await loadMessages(sessionId.value)
}

const loadMessages = async (sid, { silent = false, keepIfEmpty = false } = {}) => {
  if (!sid) return
  if (!silent) loadingMessages.value = true
  try {
    const list = await sessionMessages(sid)
    const mapped = (list || []).map((m) => ({
      key: (m.senderType === 1 ? 'u-' : 'a-') + m.id,
      role: m.senderType === 1 ? 'user' : 'ai',
      content: m.content || '',
      time: m.createdAt
    }))
    if (mapped.length === 0 && keepIfEmpty) {
      messages.value = messages.value.map((m) => ({ ...m, pending: false }))
    } else {
      messages.value = mapped
    }
    scrollToBottom(true)
  } catch {
    // 无权限/已删除等由请求层提示
    if (!silent) {
      started.value = false
      messages.value = []
    }
  } finally {
    loadingMessages.value = false
  }
}

// ---------------- 发送消息（流式） ----------------
const sendMessage = () => {
  const content = input.value.trim()
  if (!content || streaming.value || !sessionId.value) return

  messages.value.push({
    key: 'u-' + Date.now(),
    role: 'user',
    content,
    time: new Date().toISOString()
  })
  input.value = ''
  nextTick(() => {
    if (inputRef.value) inputRef.value.style.height = 'auto'
  })
  runStream(content)
}

const runStream = (content) => {
  const aiKey = 'a-' + Date.now()
  messages.value.push({
    key: aiKey,
    role: 'ai',
    content: '',
    pending: true,
    time: new Date().toISOString()
  })
  const aiMsg = messages.value[messages.value.length - 1]

  streaming.value = true
  scrollToBottom(true)

  streamHandle = streamChat(
    { sessionId: sessionId.value, userMessage: content },
    {
      onMessage: (fragment) => {
        aiMsg.content += fragment
        if (autoScroll) scrollToBottom()
      },
      onDone: () => {
        aiMsg.pending = false
        if (!aiMsg.content) {
          aiMsg.content = '（这次没有收到回复，可以再发一次试试）'
          aiMsg.error = true
        }
        streaming.value = false
        streamHandle = null
        loadSessions()
      },
      onError: (err) => {
        aiMsg.pending = false
        aiMsg.error = true
        if (!aiMsg.content) {
          aiMsg.content = err?.message?.includes('登录')
            ? '登录已过期，请重新登录后再试。'
            : '（连接中断了，可以点下面的"重新生成"再试一次）'
        }
        streaming.value = false
        streamHandle = null
      }
    }
  )
}

const stopStreaming = () => {
  streamHandle?.abort()
  streamHandle = null
  streaming.value = false
  const last = messages.value[messages.value.length - 1]
  if (last && last.role === 'ai') {
    last.pending = false
    if (!last.content) last.content = '（已停止生成）'
  }
}

// 重新生成最后一条 AI 回复
const retry = (index) => {
  if (streaming.value) return
  // 找到这条 AI 消息之前的最后一条用户消息
  let userText = ''
  for (let i = index - 1; i >= 0; i--) {
    if (messages.value[i].role === 'user') {
      userText = messages.value[i].content
      break
    }
  }
  if (!userText) return
  messages.value.splice(index, 1)
  runStream(userText)
}

// ---------------- 删除会话 ----------------
const removeSession = async (s) => {
  try {
    await ElMessageBox.confirm('删除后这段对话就无法找回了，确定删除吗？', '删除对话', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger'
    })
  } catch {
    return
  }
  try {
    await deleteSession(s.id)
    sessions.value = sessions.value.filter((item) => item.id !== s.id)
    if (String(s.id) === String(sessionId.value.replace('session_', ''))) newChat()
    ElMessage.success('已删除')
  } catch {
    /* 已提示 */
  }
}

// ---------------- 滚动与交互 ----------------
const showTime = (index) => {
  if (index === 0) return true
  const prev = messages.value[index - 1]
  const cur = messages.value[index]
  if (!prev?.time || !cur?.time) return false
  return new Date(cur.time) - new Date(prev.time) > 5 * 60 * 1000
}

const onScroll = () => {
  const el = listRef.value
  if (!el) return
  autoScroll = el.scrollHeight - el.scrollTop - el.clientHeight < 120
}

const scrollToBottom = (force = false) => {
  nextTick(() => {
    const el = listRef.value
    if (!el) return
    if (force || autoScroll) el.scrollTop = el.scrollHeight
  })
}

const autoGrow = () => {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 180) + 'px'
}

const copyText = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败，请手动选择文字')
  }
}

// ---------------- 生命周期 ----------------
watch(
  () => route.params.sessionId,
  (val, old) => {
    if (val === old) return
    if (!val) return
    if (val === sessionId.value) return
    started.value = true
    sessionId.value = val
    loadMessages(val)
  }
)

onMounted(async () => {
  if (auth.isLoggedIn) auth.refresh()
  await loadSessions()

  const sid = route.params.sessionId
  if (sid) {
    started.value = true
    sessionId.value = sid
    await loadMessages(sid)
  } else {
    nextTick(() => firstInputRef.value?.focus())
  }
})

onBeforeUnmount(() => {
  streamHandle?.abort()
})
</script>

<style scoped>
.consultation {
  flex: 1;
  display: flex;
  min-height: 0;
  background: #fff;
}

/* ================= 左侧悬浮工具条（DeepSeek 风格） ================= */
.rail {
  width: 58px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 14px 0;
  background: #f8fbf9;
  border-right: 1px solid var(--border-light);
}

.rail-pill {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 5px;
  border-radius: 12px;
  background: #fff;
  border: 1px solid var(--border-light);
  box-shadow: var(--shadow-xs);
}

.rail-btn {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 15px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.18s;
}

.rail-btn:hover {
  background: var(--brand-50);
  color: var(--brand-600);
}

/* ================= 左侧历史 ================= */
.history {
  width: 268px;
  flex-shrink: 0;
  border-right: 1px solid var(--border-light);
  background: #f8fbf9;
  display: flex;
  flex-direction: column;
  transition: width 0.22s ease;
}

.history.collapsed {
  width: 0;
  overflow: hidden;
  border-right-color: transparent;
}

.history-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 14px 10px 10px;
}

.history-label {
  font-size: 11.5px;
  color: var(--text-placeholder);
  letter-spacing: 0.6px;
  padding: 8px 8px 6px;
  font-weight: 600;
}

.history-items {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.history-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 9px 10px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.18s;
}

.history-item:hover {
  background: #f0f2fb;
}

.history-item.active {
  background: #fff;
  box-shadow: 0 2px 10px rgba(91, 154, 114, 0.1);
}

.hi-main {
  flex: 1;
  min-width: 0;
}

.hi-title {
  font-size: 13px;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.5;
}

.history-item.active .hi-title {
  color: var(--brand-600);
  font-weight: 600;
}

.hi-meta {
  font-size: 11px;
  color: var(--text-placeholder);
  display: flex;
  gap: 5px;
  margin-top: 2px;
}

.hi-del {
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  border: none;
  background: transparent;
  color: var(--text-placeholder);
  border-radius: 7px;
  cursor: pointer;
  opacity: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.18s;
}

.history-item:hover .hi-del {
  opacity: 1;
}

.hi-del:hover {
  background: #ffeceb;
  color: var(--danger);
}

.history-empty {
  padding: 30px 12px;
  text-align: center;
  color: var(--text-placeholder);
}

.history-empty p {
  font-size: 13px;
  margin-bottom: 4px;
  color: var(--text-secondary);
}

.history-empty span {
  font-size: 11.5px;
  line-height: 1.7;
}

.history-skeleton {
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sk-line {
  height: 12px;
  border-radius: 6px;
  background: linear-gradient(90deg, #e8efe9 25%, #f6f7fb 37%, #e8efe9 63%);
  background-size: 400% 100%;
  animation: shimmer 1.4s infinite;
}

.sk-line:nth-child(2n) { width: 78%; }
.sk-line:nth-child(3n) { width: 88%; }

@keyframes shimmer {
  0% { background-position: 100% 50%; }
  100% { background-position: 0 50%; }
}

.history-foot {
  padding: 12px;
  border-top: 1px solid var(--border-light);
}

.tip-card {
  padding: 12px;
  border-radius: 11px;
  background: #f4f8f5;
  border: 1px solid #e4efe7;
}

.tip-emoji {
  font-size: 14px;
}

.tip-card p {
  font-size: 11.5px;
  line-height: 1.7;
  color: #6a8571;
  margin-top: 4px;
}

.tip-card b {
  color: #3f7a52;
}

/* ================= 右侧主区 ================= */
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
}

/* ================= 欢迎区 ================= */
.welcome {
  flex: 1;
  overflow-y: auto;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 24px;
  background:
    radial-gradient(900px 380px at 50% -10%, #f2f3ff 0%, rgba(247, 248, 252, 0) 70%),
    #fff;
}

.welcome-inner {
  width: 100%;
  max-width: 620px;
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: -4vh;
}

.welcome-title {
  font-size: 30px;
  font-weight: 780;
  letter-spacing: -0.3px;
  color: var(--text-primary);
  margin-bottom: 12px;
  text-align: center;
}

.welcome-sub {
  font-size: 14.5px;
  color: var(--text-secondary);
  text-align: center;
  line-height: 1.7;
  margin-bottom: 36px;
  max-width: 480px;
}

.welcome-tip {
  font-size: 11.5px;
  color: var(--text-placeholder);
  margin-top: 14px;
}

/* 欢迎页的大输入框：比对话中的输入框更舒展 */
.composer.big {
  border-radius: 18px;
  box-shadow: 0 8px 28px rgba(91, 154, 114, 0.1), var(--shadow-sm);
}

.composer.big textarea {
  padding: 17px 19px 8px;
  font-size: 14.5px;
  min-height: 120px;
}

.composer.big .composer-bar {
  padding: 6px 14px 14px 19px;
}

/* ================= 输入框 ================= */
.composer {
  width: 100%;
  border-radius: 16px;
  border: 1.5px solid var(--border-color);
  background: #fff;
  transition: border-color 0.2s, box-shadow 0.2s;
  box-shadow: var(--shadow-sm);
}

.composer.focused {
  border-color: var(--brand-400);
  box-shadow: 0 0 0 4px rgba(91, 154, 114, 0.1), var(--shadow-sm);
}

.composer textarea {
  width: 100%;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  padding: 15px 17px 6px;
  font-size: 14px;
  line-height: 1.7;
  font-family: inherit;
  color: var(--text-primary);
  max-height: 180px;
}

.composer textarea::placeholder {
  color: var(--text-placeholder);
}

.composer-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 12px 12px 17px;
  gap: 12px;
}

.composer-bar.compact {
  padding: 4px 10px 10px 17px;
}

.counter {
  font-size: 11.5px;
  color: var(--text-placeholder);
}

.bar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.hint {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11.5px;
  color: var(--text-placeholder);
}

.send {
  height: 36px;
  min-width: 36px;
  padding: 0 16px;
  border: none;
  border-radius: 10px;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 5px;
  justify-content: center;
  transition: transform 0.18s, box-shadow 0.18s, opacity 0.18s;
  box-shadow: 0 6px 16px rgba(125, 179, 143, 0.3);
}

.send:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(125, 179, 143, 0.4);
}

.send:disabled {
  opacity: 0.45;
  cursor: not-allowed;
  box-shadow: none;
}

.stop {
  height: 34px;
  padding: 0 13px;
  border-radius: 10px;
  border: 1px solid #f0dcdc;
  background: #fff5f5;
  color: #d9534f;
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
}

.stop-square {
  width: 8px;
  height: 8px;
  border-radius: 2px;
  background: #d9534f;
}

.spinner {
  width: 15px;
  height: 15px;
  border: 2px solid rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.75s linear infinite;
}

.spinner.dark {
  border-color: #dfe3f0;
  border-top-color: var(--brand-500);
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* ================= 对话区 ================= */
.chat {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: 22px 24px 8px;
}

.messages-inner {
  max-width: 780px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.loading-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  padding: 40px 0;
  color: var(--text-placeholder);
  font-size: 13px;
}

.time-divider {
  text-align: center;
  font-size: 11.5px;
  color: var(--text-placeholder);
  position: relative;
  margin: 2px 0;
}

.row {
  display: flex;
  gap: 11px;
  align-items: flex-start;
}

.row.user {
  flex-direction: row-reverse;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

.avatar.ai {
  background: #fff;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(125, 179, 143, 0.28);
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.avatar.user {
  background: #f1f3f9;
  color: var(--text-secondary);
}

.bubble-wrap {
  max-width: min(74%, 620px);
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.row.user .bubble-wrap {
  align-items: flex-end;
}

.bubble {
  padding: 11px 15px;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.78;
  word-break: break-word;
}

.bubble.ai {
  background: #f4f7f4;
  color: var(--text-primary);
  border: 1px solid #f0f2f8;
  border-top-left-radius: 5px;
}

.bubble.ai.error {
  background: #fffaf6;
  border-color: #f7e6d8;
  color: #9a6b3d;
}

.bubble.user {
  background: var(--brand-gradient);
  color: #fff;
  border-top-right-radius: 5px;
  box-shadow: 0 6px 16px rgba(125, 179, 143, 0.24);
  white-space: pre-wrap;
}

.thinking {
  display: flex;
  gap: 4px;
  padding: 5px 2px;
}

.thinking span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #c6cbe0;
  animation: bounce 1.3s infinite;
}

.thinking span:nth-child(2) { animation-delay: 0.15s; }
.thinking span:nth-child(3) { animation-delay: 0.3s; }

@keyframes bounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.55; }
  30% { transform: translateY(-5px); opacity: 1; }
}

.caret {
  display: inline-block;
  width: 2px;
  height: 14px;
  background: var(--brand-500);
  margin-left: 2px;
  vertical-align: -2px;
  animation: blink 1s step-end infinite;
}

@keyframes blink {
  50% { opacity: 0; }
}

.msg-actions {
  display: flex;
  gap: 6px;
  opacity: 0;
  transition: opacity 0.2s;
}

.row:hover .msg-actions {
  opacity: 1;
}

.mini-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 3px 8px;
  border: none;
  background: transparent;
  color: var(--text-placeholder);
  font-size: 11.5px;
  font-family: inherit;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.18s;
}

.mini-btn:hover {
  background: #f2f4fa;
  color: var(--brand-600);
}

.mini-btn.warn {
  color: #c98b4a;
}

/* Markdown 排版 */
.markdown :deep(.md-p) {
  margin: 0 0 8px;
}

.markdown :deep(.md-p:last-child) {
  margin-bottom: 0;
}

.markdown :deep(.md-h) {
  font-size: 14.5px;
  font-weight: 700;
  margin: 12px 0 6px;
  color: var(--text-primary);
}

.markdown :deep(.md-ul),
.markdown :deep(.md-ol) {
  margin: 4px 0 8px;
  padding-left: 20px;
}

.markdown :deep(li) {
  margin-bottom: 3px;
}

.markdown :deep(strong) {
  color: #2b3050;
  font-weight: 650;
}

.markdown :deep(.md-code) {
  background: #eef0f8;
  padding: 1px 5px;
  border-radius: 4px;
  font-size: 12.5px;
  font-family: ui-monospace, Consolas, monospace;
}

.markdown :deep(.md-pre) {
  background: #2b3050;
  color: #e8eaf5;
  padding: 12px 14px;
  border-radius: 10px;
  overflow-x: auto;
  margin: 8px 0;
  font-size: 12.5px;
}

.markdown :deep(.md-quote) {
  border-left: 3px solid var(--brand-300);
  padding: 2px 0 2px 12px;
  color: var(--text-secondary);
  margin: 6px 0;
}

.markdown :deep(.md-hr) {
  border: none;
  border-top: 1px solid #e3ece5;
  margin: 10px 0;
}

.markdown :deep(a) {
  color: var(--brand-600);
}

/* 底部输入栏 */
.composer-wrap {
  flex-shrink: 0;
  padding: 10px 24px 14px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0) 0%, #fff 30%);
}

.composer-wrap .composer {
  max-width: 780px;
  margin: 0 auto;
}

@media (max-width: 860px) {
  .history {
    position: absolute;
    z-index: 20;
    height: 100%;
    box-shadow: var(--shadow-lg);
  }
  .history.collapsed {
    width: 0;
    overflow: hidden;
    border: none;
  }
  .welcome-title {
    font-size: 22px;
  }
  .messages,
  .composer-wrap {
    padding-left: 14px;
    padding-right: 14px;
  }
  .bubble-wrap {
    max-width: 84%;
  }
}
</style>
