<template>
  <div class="home">
    <div class="home-scroll">
      <!-- ================= Hero ================= -->
      <section class="hero">
        <div class="hero-blob blob-a"></div>
        <div class="hero-blob blob-b"></div>
        <div class="hero-blob blob-c"></div>

        <div class="hero-inner">
          <div class="hero-copy">
            <!-- <div class="hero-badge">
              <span class="pulse-dot"></span>
              AI 陪伴 · 随时都在，不评判你
            </div> -->
            <h1 class="hero-title">
              先把心里的那块石头<br />
              <span class="gradient-text">放下来一点点</span>
            </h1>
            <p class="hero-desc">
              这里是心屿。你可以聊聊今天的委屈、说不出口的压力、莫名其妙的好心情。
              <br class="pc-only" />
              我们不会评判你，也不会替你下结论，只是安静地陪你把感受说清楚。
            </p>

            <div class="hero-actions">
              <el-button type="primary" size="large" round class="cta-main" @click="goConsultation">
                <el-icon class="cta-icon"><ChatDotRound /></el-icon>
                开始倾诉
              </el-button>
              <el-button size="large" round class="cta-ghost" @click="goEmotionDiary">
                <el-icon class="cta-icon"><EditPen /></el-icon>
                记录心情
              </el-button>
            </div>

            <!-- <div class="hero-stats">
              <div class="stat" v-for="s in stats" :key="s.label">
                <span class="stat-value">{{ s.value }}</span>
                <span class="stat-label">{{ s.label }}</span>
              </div>
            </div> -->
          </div>

          <!-- 右侧：模拟对话卡片 -->
          <div class="hero-visual">
            <div class="chat-card">
              <div class="chat-card-head">
                <span class="dot red"></span>
                <span class="dot yellow"></span>
                <span class="dot green"></span>
                <span class="chat-card-title">心屿 · 正在倾听</span>
              </div>
              <div class="chat-body">
                <div class="msg user">最近老是失眠，一想到毕业就慌。</div>
                <div class="msg ai">
                  <div class="ai-avatar">屿</div>
                  <div class="bubble">
                    听起来这段时间你一直绷着，连睡觉都没法放松。<br />
                    是"不知道以后做什么"更让你慌，还是"怕自己做得不够好"？
                  </div>
                </div>
                <div class="msg user">两个都有吧…</div>
                <div class="typing">
                  <span></span><span></span><span></span>
                </div>
              </div>
            </div>
            <div>
              <br>
              <br>
              <br>
              <br>
              <br>
              <br>
              <br>
              <br>
              <br>
              <br>
              <br>
              
            </div>
            <!-- <div class="float-card fc-mood">
              <div class="fc-icon mood">☀️</div>
              <div>
                <div class="fc-value">+18%</div>
                <div class="fc-label">本周情绪指数</div>
              </div>
            </div> -->
            <!-- <div class="float-card fc-diary">
              <div class="fc-icon diary">📖</div>
              <div>
                <div class="fc-value">连续 7 天</div>
                <div class="fc-label">记录心情</div>
              </div>
            </div> -->
          </div>
        </div>
      </section>

      <!-- ================= 功能 ================= -->
      <section class="section">
        <div class="section-head">
          <span class="eyebrow">可以做的事</span>
          <h2>三种方式，照顾此刻的自己</h2>
          <p>不需要准备好什么，从最小的一步开始就可以</p>
        </div>

        <div class="feature-grid">
          <div v-for="f in features" :key="f.title" class="feature-card" @click="router.push(f.path)">
            <div class="feature-icon" :style="{ background: f.bg, color: f.color }">
              <el-icon><component :is="f.icon" /></el-icon>
            </div>
            <h3>{{ f.title }}</h3>
            <p>{{ f.desc }}</p>
            <span class="feature-link">
              {{ f.action }}
              <el-icon><ArrowRight /></el-icon>
            </span>
          </div>
        </div>
      </section>

      <!-- ================= 情绪小站 ================= -->
      <section class="section">
        <div class="mood-panel">
          <div class="mood-left">
            <h2>先测测此刻的心情？</h2>
            <p>选一个最接近的，我们会给你一点小小的回应。</p>
            <div class="mood-list">
              <button v-for="m in moods" :key="m.score" class="mood-btn" :class="{ picked: pickedMood === m.score }"
                @click="pickMood(m)">
                <span class="mood-emoji">{{ m.emoji }}</span>
                <span class="mood-text">{{ m.text }}</span>
              </button>
            </div>
          </div>
          <div class="mood-right" :class="{ active: !!pickedMood }">
            <template v-if="pickedMood">
              <div class="mood-resp-emoji">{{ currentMood.emoji }}</div>
              <p class="mood-resp">{{ currentMood.reply }}</p>
              <el-button type="primary" round plain @click="goConsultation">
                想多说一点
              </el-button>
            </template>
            <template v-else>
              <div class="mood-empty">
                <div class="mood-empty-icon">🌤️</div>
                <p>情绪没有好坏，先看见它就好</p>
              </div>
            </template>
          </div>
        </div>
      </section>

      <!-- ================= 如何开始 ================= -->
      <section class="section">
        <div class="section-head">
          <span class="eyebrow">怎么开始</span>
          <h2>三步，十分钟</h2>
        </div>
        <div class="steps">
          <div v-for="(s, i) in steps" :key="s.title" class="step">
            <div class="step-num">{{ String(i + 1).padStart(2, '0') }}</div>
            <h4>{{ s.title }}</h4>
            <p>{{ s.desc }}</p>
          </div>
        </div>
      </section>

      <!-- ================= 声明 ================= -->
      <section class="section">
        <div class="notice">
          <el-icon class="notice-icon"><WarningFilled /></el-icon>
          <div>
            <strong>关于陪伴的边界</strong>
            <p>
              心屿提供的是情绪陪伴与自我梳理，不是医疗诊断，也不能替代专业心理咨询。

            </p>
          </div>
        </div>
      </section>

      <!-- ================= 页脚 ================= -->
      <footer class="footer">
        <div class="footer-inner">
          <div class="footer-brand">
            <span class="footer-name">心屿 · 心理健康 AI 助手</span>
            <span class="footer-desc">AI 陪伴不能替代专业心理咨询，如遇严重困扰请及时寻求专业帮助。</span>
          </div>
          <div class="footer-links">
            <!-- <span>心理援助热线 12356</span> -->
            <!-- <span class="dot">·</span> -->
            <span>© 2026 心屿</span>
          </div>
        </div>
      </footer>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ChatDotRound, EditPen, ArrowRight, WarningFilled
} from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

// const stats = computed(() => [
//   { value: '7×24', label: '随时可聊' },
//   { value: '0 元', label: '完全免费' },
//   { value: '100%', label: '匿名倾诉' }
// ])

const features = [
  {
    title: 'AI 心理陪伴',
    desc: '像和一个有耐心的朋友聊天。它会先听懂你的感受，再陪你找到下一步。',
    action: '去聊聊',
    path: '/consultation',
    icon: 'ChatDotRound',
    bg: '#eef6f0',
    color: '#5b9a72'
  },
  {
    title: '情绪日记',
    desc: '每天几十秒，记下心情、睡眠和压力。看得见的规律，比想象的更容易掌握。',
    action: '记一笔',
    path: '/emotion-diary',
    icon: 'Notebook',
    bg: '#eefaf3',
    color: '#2fa86a'
  },
  {
    title: '心理知识库',
    desc: '焦虑、失眠、人际关系、自我认同……用看得懂的方式，认识自己的情绪。',
    action: '去看看',
    path: '/knowledge',
    icon: 'Reading',
    bg: '#fff5e9',
    color: '#e08a2e'
  }
]

const moods = [
  { score: 2, emoji: '😞', text: '很糟', reply: '今天确实很难。不用马上振作，先允许自己难过一会儿。想说的话，我一直在这儿。' },
  { score: 4, emoji: '😕', text: '有点低落', reply: '有点闷闷的对吧？有时候只是需要有人知道你今天不太好过。' },
  { score: 6, emoji: '😐', text: '一般', reply: '平平淡淡也挺好的。要不要说说今天有什么小事，让你多看了两眼？' },
  { score: 8, emoji: '🙂', text: '还不错', reply: '挺好呀，这份安稳值得记下来。是什么让你今天感觉还行的？' },
  { score: 10, emoji: '😄', text: '很开心', reply: '哇，今天发生了什么好事？说出来，让这份开心多留一会儿。' }
]

const pickedMood = ref(null)
const currentMood = computed(() => moods.find((m) => m.score === pickedMood.value) || moods[0])

const steps = [
  { title: '说说此刻', desc: '不用组织语言，一句"我今天很累"就可以开始。' },
  { title: '慢慢理清', desc: 'AI 会帮你把糊成一团的感受，拆成可以说清楚的部分。' },
  { title: '带走一点方法', desc: '得到一个今晚就能试的小动作，而不是空洞的"加油"。' }
]

const pickMood = (m) => {
  pickedMood.value = m.score
}

const requireLogin = () => {
  if (auth.isLoggedIn) return true
  ElMessage.warning('登录后就可以开始啦')
  router.push({ path: '/auth/login', query: { redirect: '/consultation' } })
  return false
}

const goConsultation = () => {
  if (!requireLogin()) return
  router.push('/consultation')
}

const goEmotionDiary = () => {
  if (!requireLogin()) return
  router.push('/emotion-diary')
}

onMounted(() => {
  // 静默刷新用户信息，保证刷新页面后昵称/头像是最新的
  if (auth.isLoggedIn) auth.refresh()
})
</script>

<style scoped>
.home {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--bg-page);
}

.home-scroll {
  padding-bottom: 0;
}

/* ================= 页脚（仅首页，滚动到底部可见） ================= */
.footer {
  margin-top: 24px;
  border-top: 1px solid var(--border-light);
  background: #fff;
}

.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 16px 28px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.footer-brand {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.footer-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-regular);
}

.footer-desc {
  font-size: 12px;
  color: var(--text-placeholder);
}

.footer-links {
  font-size: 12px;
  color: var(--text-placeholder);
  display: flex;
  gap: 8px;
  align-items: center;
}

/* ================= Hero ================= */
.hero {
  position: relative;
  overflow: hidden;
  padding: 56px 24px 68px;
  background: linear-gradient(180deg, #f2f7f3 0%, #f5f9f5 48%, var(--bg-page) 100%);
}

.hero-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  pointer-events: none;
}

.blob-a {
  width: 420px;
  height: 420px;
  background: rgba(139, 152, 246, 0.32);
  top: -160px;
  left: -80px;
}

.blob-b {
  width: 380px;
  height: 380px;
  background: rgba(200, 140, 230, 0.28);
  top: -80px;
  right: -60px;
}

.blob-c {
  width: 300px;
  height: 300px;
  background: rgba(120, 200, 230, 0.18);
  bottom: -140px;
  left: 40%;
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 1140px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 56px;
  align-items: center;
}

.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px 6px 10px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid #e4e7fb;
  color: var(--brand-600);
  font-size: 12.5px;
  font-weight: 500;
  box-shadow: var(--shadow-xs);
  margin-bottom: 22px;
}

.pulse-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--success);
  box-shadow: 0 0 0 0 rgba(52, 199, 123, 0.6);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(52, 199, 123, 0.55); }
  70% { box-shadow: 0 0 0 8px rgba(52, 199, 123, 0); }
  100% { box-shadow: 0 0 0 0 rgba(52, 199, 123, 0); }
}

.hero-title {
  font-size: 46px;
  line-height: 1.32;
  font-weight: 800;
  letter-spacing: -0.5px;
  color: var(--text-primary);
  margin-bottom: 20px;
}

.hero-desc {
  font-size: 15px;
  line-height: 1.85;
  color: var(--text-secondary);
  margin-bottom: 34px;
}

.hero-actions {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 40px;
}

.cta-main {
  height: 50px;
  padding: 0 30px;
  font-size: 15px;
  font-weight: 600;
  border: none;
  background: var(--brand-gradient);
  box-shadow: 0 12px 28px rgba(125, 179, 143, 0.36);
  transition: transform 0.2s, box-shadow 0.2s;
}

.cta-main:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 34px rgba(125, 179, 143, 0.44);
  background: var(--brand-gradient);
}

.cta-ghost {
  height: 50px;
  padding: 0 26px;
  font-size: 15px;
  font-weight: 500;
  background: #fff;
  border: 1px solid var(--border-color);
  color: var(--text-regular);
  box-shadow: var(--shadow-sm);
}

.cta-ghost:hover {
  border-color: var(--brand-300);
  color: var(--brand-600);
  background: #fff;
}

.cta-icon {
  margin-right: 7px;
  font-size: 17px;
}

.hero-stats {
  display: flex;
  gap: 38px;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.stat-value {
  font-size: 21px;
  font-weight: 800;
  color: var(--text-primary);
  letter-spacing: -0.3px;
}

.stat-label {
  font-size: 12px;
  color: var(--text-placeholder);
}

/* ---------- 右侧对话卡片 ---------- */
.hero-visual {
  position: relative;
}

.chat-card {
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 26px 60px rgba(90, 99, 211, 0.16);
  border: 1px solid #eef0fb;
  overflow: hidden;
  transform: rotate(-1.2deg);
}

.chat-card-head {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 13px 18px;
  border-bottom: 1px solid var(--border-light);
  background: #f8fbf9;
}

.dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
}

.dot.red { background: #ffbdb6; }
.dot.yellow { background: #ffe0a3; }
.dot.green { background: #b9e8c9; }

.chat-card-title {
  margin-left: 8px;
  font-size: 12.5px;
  color: var(--text-placeholder);
}

.chat-body {
  padding: 22px 18px 24px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  background: linear-gradient(180deg, #fff 0%, #fafcfa 100%);
}

.msg {
  font-size: 13.5px;
  line-height: 1.72;
}

.msg.user {
  align-self: flex-end;
  max-width: 78%;
  background: var(--brand-gradient);
  color: #fff;
  padding: 11px 15px;
  border-radius: 16px 16px 4px 16px;
  box-shadow: 0 8px 18px rgba(125, 179, 143, 0.28);
}

.msg.ai {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.ai-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--brand-gradient-soft);
  color: var(--brand-600);
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  border: 1px solid #e3e7fb;
}

.msg.ai .bubble {
  background: #f6f7fd;
  color: var(--text-regular);
  padding: 11px 15px;
  border-radius: 4px 16px 16px 16px;
  max-width: 84%;
}

.typing {
  display: flex;
  gap: 4px;
  margin-left: 38px;
  padding: 10px 14px;
  background: #f6f7fd;
  border-radius: 4px 14px 14px 14px;
  width: fit-content;
}

.typing span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c3c8de;
  animation: bounce 1.3s infinite;
}

.typing span:nth-child(2) { animation-delay: 0.15s; }
.typing span:nth-child(3) { animation-delay: 0.3s; }

@keyframes bounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.6; }
  30% { transform: translateY(-5px); opacity: 1; }
}

.float-card {
  position: absolute;
  background: #fff;
  border-radius: 14px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  gap: 11px;
  box-shadow: 0 14px 34px rgba(90, 99, 211, 0.14);
  border: 1px solid #f0f2fb;
  animation: floaty 5s ease-in-out infinite;
}

.fc-mood {
  top: -22px;
  left: -26px;
}

.fc-diary {
  bottom: -24px;
  right: -18px;
  animation-delay: 1.6s;
}

@keyframes floaty {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-9px); }
}

.fc-icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
}

.fc-icon.mood { background: #fff3e6; }
.fc-icon.diary { background: #eefaf3; }

.fc-value {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
  line-height: 1.3;
}

.fc-label {
  font-size: 11px;
  color: var(--text-placeholder);
}

/* ================= 通用 Section ================= */
.section {
  max-width: 1140px;
  margin: 0 auto;
  padding: 44px 24px 0;
}

.section-head {
  text-align: center;
  margin-bottom: 34px;
}

.eyebrow {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 1.5px;
  color: var(--brand-500);
  background: var(--brand-100);
  padding: 4px 12px;
  border-radius: 99px;
  margin-bottom: 14px;
}

.section-head h2 {
  font-size: 27px;
  font-weight: 750;
  letter-spacing: -0.3px;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.section-head p {
  font-size: 14px;
  color: var(--text-secondary);
}

/* ---------- 功能卡 ---------- */
.feature-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.feature-card {
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  padding: 26px 24px 22px;
  cursor: pointer;
  transition: transform 0.25s, box-shadow 0.25s, border-color 0.25s;
  display: flex;
  flex-direction: column;
}

.feature-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
  border-color: #e2e6fa;
}

.feature-icon {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 21px;
  margin-bottom: 18px;
}

.feature-card h3 {
  font-size: 16.5px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 9px;
}

.feature-card p {
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--text-secondary);
  flex: 1;
  margin-bottom: 16px;
}

.feature-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  font-weight: 600;
  color: var(--brand-500);
}

/* ---------- 情绪小站 ---------- */
.mood-panel {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 0;
  background: #fff;
  border-radius: var(--radius-xl);
  border: 1px solid var(--border-color);
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.mood-left {
  padding: 34px 32px;
}

.mood-left h2 {
  font-size: 21px;
  font-weight: 750;
  margin-bottom: 8px;
}

.mood-left > p {
  font-size: 13.5px;
  color: var(--text-secondary);
  margin-bottom: 22px;
}

.mood-list {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.mood-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 12px 14px;
  min-width: 82px;
  border-radius: 14px;
  border: 1.5px solid var(--border-color);
  background: #fff;
  cursor: pointer;
  transition: all 0.2s;
  font-family: inherit;
}

.mood-btn:hover {
  border-color: var(--brand-300);
  background: var(--brand-50);
  transform: translateY(-2px);
}

.mood-btn.picked {
  border-color: var(--brand-500);
  background: var(--brand-50);
  box-shadow: 0 6px 16px rgba(91, 154, 114, 0.18);
}

.mood-emoji {
  font-size: 24px;
  line-height: 1;
}

.mood-text {
  font-size: 12px;
  color: var(--text-regular);
}

.mood-right {
  padding: 34px 30px;
  background: var(--brand-gradient-soft);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  text-align: center;
  transition: background 0.4s;
}

.mood-resp-emoji {
  font-size: 44px;
  animation: pop 0.45s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes pop {
  from { transform: scale(0.4); opacity: 0; }
  to { transform: scale(1); opacity: 1; }
}

.mood-resp {
  font-size: 14px;
  line-height: 1.85;
  color: var(--text-regular);
  max-width: 300px;
}

.mood-empty {
  color: var(--text-placeholder);
  font-size: 13px;
}

.mood-empty-icon {
  font-size: 38px;
  margin-bottom: 10px;
  opacity: 0.75;
}

/* ---------- 步骤 ---------- */
.steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.step {
  position: relative;
  padding: 26px 22px;
  border-radius: var(--radius-lg);
  background: #fff;
  border: 1px solid var(--border-color);
}

.step-num {
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -1px;
  background: var(--brand-gradient);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  margin-bottom: 12px;
}

.step h4 {
  font-size: 15.5px;
  font-weight: 700;
  margin-bottom: 7px;
}

.step p {
  font-size: 13px;
  line-height: 1.75;
  color: var(--text-secondary);
}

/* ---------- 声明 ---------- */
.notice {
  display: flex;
  gap: 14px;
  padding: 20px 24px;
  border-radius: var(--radius-lg);
  background: #fffbf2;
  border: 1px solid #fbeccd;
}

.notice-icon {
  color: var(--warning);
  font-size: 19px;
  flex-shrink: 0;
  margin-top: 2px;
}

.notice strong {
  display: block;
  font-size: 13.5px;
  color: #8a6318;
  margin-bottom: 5px;
}

.notice p {
  font-size: 13px;
  line-height: 1.8;
  color: #a07a35;
}

/* ---------- 响应式 ---------- */
@media (max-width: 980px) {
  .hero-inner {
    grid-template-columns: 1fr;
    gap: 44px;
  }
  .hero-title {
    font-size: 34px;
  }
  .hero-visual {
    max-width: 460px;
    margin: 0 auto;
  }
  .feature-grid,
  .steps {
    grid-template-columns: 1fr;
  }
  .mood-panel {
    grid-template-columns: 1fr;
  }
  .pc-only {
    display: none;
  }
}
</style>
