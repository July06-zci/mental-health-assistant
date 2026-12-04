<template>
  <div class="diary">
    <div class="diary-scroll">
      <!-- ============ 顶部标题 ============ -->
      <div class="page-head">
        <div class="head-left">
          <h1>情绪日记</h1>
          <p>{{ headSub }}</p>
        </div>
        <div class="head-right">
          <div class="streak" v-if="overview">
            <span class="streak-num">{{ overview.streakDays || 0 }}</span>
            <span class="streak-label">连续记录天数</span>
          </div>
          <el-button type="primary" round @click="scrollToForm" v-if="!isMobile">
            <el-icon><EditPen /></el-icon>
            {{ todayRecorded ? '修改今天的记录' : '记录今天' }}
          </el-button>
        </div>
      </div>

      <!-- ============ 数据概览 ============ -->
      <div class="stat-row">
        <div class="stat-card" v-for="s in statCards" :key="s.label">
          <div class="stat-icon" :style="{ background: s.bg, color: s.color }">
            <el-icon><component :is="s.icon" /></el-icon>
          </div>
          <div class="stat-body">
            <div class="stat-value">
              {{ s.value }}
              <span class="stat-unit" v-if="s.unit">{{ s.unit }}</span>
            </div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
          <div class="stat-trend" v-if="s.trend !== null && s.trend !== undefined" :class="s.trend >= 0 ? 'up' : 'down'">
            <el-icon><component :is="s.trend >= 0 ? 'CaretTop' : 'CaretBottom'" /></el-icon>
            {{ Math.abs(s.trend) }}
          </div>
        </div>
      </div>

      <!-- ============ 主体：表单 + 洞察 ============ -->
      <div class="main-grid">
        <!-- 左：记录表单 -->
        <div class="card form-card" ref="formRef">
          <div class="card-head">
            <h3>
              {{ todayRecorded ? '修改今天的记录' : '记录今天的心情' }}
              <el-tag v-if="todayRecorded" size="small" type="success" effect="light" round>今日已记录</el-tag>
            </h3>
            <span class="card-sub">{{ todayDate }}</span>
          </div>

          <div class="field">
            <label class="field-label">
              此刻的情绪
              <span class="field-hint">{{ moodLabels[form.moodScore] }}</span>
            </label>
            <div class="mood-slider">
              <div class="mood-faces">
                <button v-for="m in moodOptions" :key="m.value" class="face" :class="{ active: form.moodScore === m.value }"
                  type="button" @click="form.moodScore = m.value">
                  <span class="face-emoji">{{ m.emoji }}</span>
                  <span class="face-score">{{ m.value }}</span>
                </button>
              </div>
            </div>
          </div>

          <div class="field">
            <label class="field-label">最接近的情绪</label>
            <div class="chip-group">
              <button v-for="e in emotions" :key="e.name" type="button" class="chip"
                :class="{ active: form.dominantEmotion === e.name }" @click="toggleEmotion(e.name)">
                <span>{{ e.emoji }}</span> {{ e.name }}
              </button>
            </div>
          </div>

          <div class="field-row">
            <div class="field">
              <label class="field-label">睡眠质量</label>
              <el-rate v-model="form.sleepQuality" :max="5" show-text :texts="sleepTexts" size="large" />
            </div>
            <div class="field">
              <label class="field-label">压力水平</label>
              <el-rate v-model="form.stressLevel" :max="5" show-text :texts="stressTexts" size="large" />
            </div>
          </div>

          <div class="field">
            <label class="field-label">是什么触发了这种情绪？</label>
            <el-input v-model="form.emotionTriggers" placeholder="例如：考试、和室友冷战、熬夜赶论文……" maxlength="200" />
            <div class="field-quick">
              <span v-for="t in triggerTips" :key="t" class="quick-tag" @click="appendTrigger(t)">+ {{ t }}</span>
            </div>
          </div>

          <div class="field">
            <label class="field-label">
              想对自己说点什么
              <span class="field-hint">{{ form.diaryContent.length }}/2000</span>
            </label>
            <el-input v-model="form.diaryContent" type="textarea" :rows="5" maxlength="2000" resize="none"
              placeholder="写写今天发生了什么、你心里怎么想的。写下来，情绪就有了出口。" />
          </div>

          <div class="form-actions">
            <span class="ai-note">
              <el-icon><MagicStick /></el-icon>
              保存后 AI 会给你一段温柔的解读
            </span>
            <el-button type="primary" size="large" round :loading="saving" class="save-btn" @click="submit">
              {{ todayRecorded ? '更新记录' : '保存日记' }}
            </el-button>
          </div>
        </div>

        <!-- 右：AI 洞察 + 趋势 -->
        <div class="side-col">
          <!-- AI 洞察 -->
          <div class="card insight-card" v-if="todayInsight">
            <div class="insight-head">
              <div class="insight-title">
                <span class="spark">✦</span> 今天的你
              </div>
              <span class="risk-tag" v-if="todayInsight.riskLevel === 'HIGH'">需要关注</span>
              <span class="risk-tag medium" v-else-if="todayInsight.riskLevel === 'MEDIUM'">有点辛苦</span>
            </div>

            <div class="insight-summary">{{ todayInsight.summary }}</div>

            <div class="score-bar">
              <div class="score-track">
                <div class="score-fill" :style="{ width: (todayInsight.score || 0) + '%' }"></div>
              </div>
              <span class="score-text">{{ todayInsight.score }}<small>/100</small></span>
            </div>

            <div class="keyword-row" v-if="todayInsight.keywords?.length">
              <span v-for="k in todayInsight.keywords" :key="k" class="kw">{{ k }}</span>
            </div>

            <p class="insight-analysis">{{ todayInsight.analysis }}</p>

            <div class="suggestion-list" v-if="todayInsight.suggestions?.length">
              <div v-for="(s, i) in todayInsight.suggestions" :key="i" class="suggestion">
                <span class="s-index">{{ i + 1 }}</span>
                <span>{{ s }}</span>
              </div>
            </div>

            <div class="encourage" v-if="todayInsight.encouragement">
              「{{ todayInsight.encouragement }}」
            </div>

            <div class="insight-foot">
              <span>{{ todayInsight.createdAt }}</span>
              <button class="refresh-insight" :disabled="analyzing" @click="refreshInsight">
                <el-icon :class="{ spinning: analyzing }"><Refresh /></el-icon>
                重新解读
              </button>
            </div>
          </div>

          <div class="card empty-insight" v-else>
            <div class="empty-icon">✦</div>
            <h4>记录后，这里会出现 AI 解读</h4>
            <p>它不会给你下结论，只会帮你把感受理清楚一点。</p>
            <div class="empty-tips" v-if="overview?.tips?.length">
              <div v-for="(t, i) in overview.tips" :key="i" class="empty-tip">
                <el-icon><Sunrise /></el-icon>
                <span>{{ t }}</span>
              </div>
            </div>
          </div>

          <!-- 趋势图 -->
          <div class="card chart-card">
            <div class="card-head">
              <h3>最近 {{ chartDays }} 天</h3>
              <el-radio-group v-model="chartDays" size="small" @change="loadOverview">
                <el-radio-button :value="7">7 天</el-radio-button>
                <el-radio-button :value="14">14 天</el-radio-button>
                <el-radio-button :value="30">30 天</el-radio-button>
              </el-radio-group>
            </div>
            <div ref="trendRef" class="chart-box"></div>
            <div v-if="overview?.emotionDistribution?.length" class="dist">
              <div class="dist-title">常出现的情绪关键词</div>
              <div class="dist-list">
                <span v-for="d in overview.emotionDistribution.slice(0, 6)" :key="d.name" class="dist-item">
                  {{ d.name }}
                  <b>{{ d.value }}</b>
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- ============ 历史记录 ============ -->
      <div class="card history-card">
        <div class="card-head">
          <h3>我的心情记录</h3>
          <span class="card-sub">共 {{ diaries.length }} 条</span>
        </div>

        <el-empty v-if="!loading && diaries.length === 0" description="还没有记录，写下第一条吧" />

        <div v-else class="timeline">
          <div v-for="d in diaries" :key="d.id" class="tl-item">
            <div class="tl-dot" :style="{ background: moodColor(d.moodScore) }"></div>
            <div class="tl-card">
              <div class="tl-head">
                <div class="tl-date">
                  <b>{{ formatDate(d.diaryDate) }}</b>
                  <span>{{ weekday(d.diaryDate) }}</span>
                </div>
                <div class="tl-moods">
                  <span class="mood-pill" :style="{ background: moodColor(d.moodScore) + '18', color: moodColor(d.moodScore) }">
                    {{ d.moodScore }}/10
                  </span>
                  <el-tag v-if="d.dominantEmotion" size="small" round effect="plain">{{ d.dominantEmotion }}</el-tag>
                </div>
                <el-dropdown trigger="click" @command="(cmd) => handleDiaryCommand(cmd, d)">
                  <button class="more-btn"><el-icon><MoreFilled /></el-icon></button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="view" :icon="View">查看 AI 解读</el-dropdown-item>
                      <el-dropdown-item command="delete" :icon="Delete" divided>删除</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>

              <div class="tl-meta">
                <span v-if="d.sleepQuality">睡眠 {{ d.sleepQuality }}/5</span>
                <span v-if="d.stressLevel">压力 {{ d.stressLevel }}/5</span>
                <span v-if="d.emotionTriggers" class="trigger">触发：{{ d.emotionTriggers }}</span>
              </div>

              <p class="tl-content" v-if="d.diaryContent">{{ d.diaryContent }}</p>

              <div class="tl-insight" v-if="parseInsight(d.aiEmotionAnalysis)">
                <span class="tl-insight-label">AI 说</span>
                {{ parseInsight(d.aiEmotionAnalysis).summary }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 历史洞察弹窗 -->
    <el-dialog v-model="detailVisible" title="那天的 AI 解读" width="520px" align-center>
      <div v-if="detailInsight" class="detail-insight">
        <div class="insight-summary">{{ detailInsight.summary }}</div>
        <p class="insight-analysis">{{ detailInsight.analysis }}</p>
        <div class="suggestion-list" v-if="detailInsight.suggestions?.length">
          <div v-for="(s, i) in detailInsight.suggestions" :key="i" class="suggestion">
            <span class="s-index">{{ i + 1 }}</span>
            <span>{{ s }}</span>
          </div>
        </div>
        <div class="encourage" v-if="detailInsight.encouragement">「{{ detailInsight.encouragement }}」</div>
      </div>
      <el-empty v-else description="这条记录还没有 AI 解读" :image-size="80" />
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { EditPen, MagicStick, Refresh, Sunrise, MoreFilled, View, Delete } from '@element-plus/icons-vue'
import {
  createEmotionDiary, myEmotionDiaries, emotionOverview, deleteMyDiary, reAnalyzeDiary
} from '@/api/user'

// ---------------- 基础数据 ----------------
const emotions = [
  { name: '平静', emoji: '🍃' },
  { name: '快乐', emoji: '😊' },
  { name: '满足', emoji: '🌤' },
  { name: '焦虑', emoji: '😰' },
  { name: '疲惫', emoji: '😮‍💨' },
  { name: '低落', emoji: '🌧' },
  { name: '愤怒', emoji: '🔥' },
  { name: '孤独', emoji: '🌙' },
  { name: '迷茫', emoji: '🌫' },
  { name: '期待', emoji: '✨' }
]

const moodOptions = [
  { value: 1, emoji: '😖' }, { value: 2, emoji: '😞' }, { value: 3, emoji: '😢' },
  { value: 4, emoji: '😕' }, { value: 5, emoji: '😐' }, { value: 6, emoji: '🙂' },
  { value: 7, emoji: '😊' }, { value: 8, emoji: '😄' }, { value: 9, emoji: '🤩' },
  { value: 10, emoji: '🥳' }
]

const moodLabels = ['', '很难受', '很低落', '有点难过', '有点闷', '还算平静', '有点开心', '挺开心', '很愉快', '特别棒', '开心到飞起']
const sleepTexts = ['很差', '较差', '一般', '较好', '很好']
const stressTexts = ['很轻松', '较低', '一般', '较高', '很大']
const triggerTips = ['睡眠不足', '学业压力', '人际关系', '家庭', '天气', '身体不适']

// ---------------- 状态 ----------------
const formRef = ref(null)
const form = reactive({
  moodScore: 6,
  dominantEmotion: '平静',
  sleepQuality: 3,
  stressLevel: 3,
  emotionTriggers: '',
  diaryContent: ''
})

const diaries = ref([])
const overview = ref(null)
const saving = ref(false)
const analyzing = ref(false)
const loading = ref(false)
const chartDays = ref(14)
const trendRef = ref(null)
const detailVisible = ref(false)
const detailInsight = ref(null)
const isMobile = ref(window.innerWidth < 900)
let trendChart = null

// ---------------- 计算属性 ----------------
const today = new Date()
const todayDate = `${today.getMonth() + 1} 月 ${today.getDate()} 日 · ${weekday(today)}`
const todayRecorded = computed(() => !!overview.value?.todayRecorded)

const headSub = computed(() => {
  const streak = overview.value?.streakDays || 0
  if (streak >= 7) return `已经连续记录 ${streak} 天，你在很认真地照顾自己。`
  if (streak >= 3) return `连续记录 ${streak} 天，继续下去会有惊喜。`
  if (todayRecorded.value) return '今天已经记过了，随时可以回来修改。'
  return '每天几十秒，慢慢看见自己的情绪规律。'
})

const todayInsight = computed(() => {
  const d = diaries.value.find((x) => isToday(x.diaryDate))
  return d ? parseInsight(d.aiEmotionAnalysis) : null
})

const statCards = computed(() => {
  const o = overview.value || {}
  return [
    {
      label: '本周情绪指数', value: o.avgMoodScore ?? '--', unit: o.avgMoodScore != null ? '/100' : '',
      icon: 'TrendCharts', bg: '#eef6f0', color: '#5b9a72', trend: o.weekOverWeek ?? null
    },
    {
      label: '平均睡眠', value: o.avgSleepQuality ?? '--', unit: o.avgSleepQuality != null ? '/5' : '',
      icon: 'Moon', bg: '#eef6ff', color: '#4a8fe0', trend: null
    },
    {
      label: '平均压力', value: o.avgStressLevel ?? '--', unit: o.avgStressLevel != null ? '/5' : '',
      icon: 'Lightning', bg: '#fff4ea', color: '#e08a2e', trend: null
    },
    {
      label: '累计记录', value: o.totalDays ?? 0, unit: '天',
      icon: 'Calendar', bg: '#eefaf3', color: '#2fa86a', trend: null
    }
  ]
})

// ---------------- 工具 ----------------
function isToday(dateStr) {
  if (!dateStr) return false
  const d = new Date(String(dateStr).replace(' ', 'T').slice(0, 10))
  const now = new Date()
  return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth() && d.getDate() === now.getDate()
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  const [y, m, d] = String(dateStr).split('-')
  return `${Number(m)}月${Number(d)}日`
}

function weekday(dateStr) {
  const date = dateStr ? new Date(String(dateStr).slice(0, 10)) : new Date()
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][date.getDay()]
}

function moodColor(score) {
  if (score == null) return '#c6cbe0'
  if (score <= 3) return '#e06c75'
  if (score <= 5) return '#e0a24a'
  if (score <= 7) return '#5b9a72'
  return '#34c77b'
}

function parseInsight(json) {
  if (!json) return null
  if (typeof json === 'object') return json
  try {
    const obj = JSON.parse(json)
    return obj && obj.summary ? obj : null
  } catch {
    return null
  }
}

const toggleEmotion = (name) => {
  form.dominantEmotion = form.dominantEmotion === name ? '' : name
}

const appendTrigger = (t) => {
  const current = form.emotionTriggers
  if (current.includes(t)) return
  form.emotionTriggers = current ? `${current}、${t}` : t
}

const scrollToForm = () => {
  formRef.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

// ---------------- 数据加载 ----------------
const loadDiaries = async () => {
  loading.value = true
  try {
    diaries.value = (await myEmotionDiaries()) || []
    fillTodayForm()
  } catch {
    diaries.value = []
  } finally {
    loading.value = false
  }
}

const fillTodayForm = () => {
  const todayItem = diaries.value.find((d) => isToday(d.diaryDate))
  if (todayItem) {
    form.moodScore = todayItem.moodScore ?? 6
    form.dominantEmotion = todayItem.dominantEmotion || ''
    form.sleepQuality = todayItem.sleepQuality ?? 3
    form.stressLevel = todayItem.stressLevel ?? 3
    form.emotionTriggers = todayItem.emotionTriggers || ''
    form.diaryContent = todayItem.diaryContent || ''
  }
}

const loadOverview = async () => {
  try {
    overview.value = await emotionOverview(chartDays.value)
    await nextTick()
    renderTrend()
  } catch {
    overview.value = null
  }
}

// ---------------- 提交 ----------------
const submit = async () => {
  if (!form.moodScore) {
    ElMessage.warning('先给此刻的情绪打个分吧')
    return
  }
  saving.value = true
  try {
    await createEmotionDiary({ ...form }, todayRecorded.value || true)
    ElMessage.success(todayRecorded.value ? '已更新今天的记录' : '已保存，看看右边的 AI 解读')
    await Promise.all([loadDiaries(), loadOverview()])
  } catch {
    /* 已统一提示 */
  } finally {
    saving.value = false
  }
}

const refreshInsight = async () => {
  const item = diaries.value.find((d) => isToday(d.diaryDate))
  if (!item) return
  analyzing.value = true
  try {
    const res = await reAnalyzeDiary(item.id)
    item.aiEmotionAnalysis = res?.aiEmotionAnalysis
    ElMessage.success('已重新解读')
  } catch {
    /* 已提示 */
  } finally {
    analyzing.value = false
  }
}

const handleDiaryCommand = async (cmd, d) => {
  if (cmd === 'view') {
    detailInsight.value = parseInsight(d.aiEmotionAnalysis)
    detailVisible.value = true
    return
  }
  if (cmd === 'delete') {
    try {
      await ElMessageBox.confirm('删除后这条记录就无法恢复了，确定吗？', '删除记录', {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      })
      await deleteMyDiary(d.id)
      ElMessage.success('已删除')
      await Promise.all([loadDiaries(), loadOverview()])
    } catch {
      /* 取消或失败 */
    }
  }
}

// ---------------- 图表 ----------------
const renderTrend = () => {
  if (!trendRef.value || !overview.value?.trend) return
  if (!trendChart) trendChart = echarts.init(trendRef.value)

  const trend = overview.value.trend
  const dates = trend.map((t) => t.date.slice(5).replace('-', '/'))
  const mood = trend.map((t) => t.moodScore)
  const sleep = trend.map((t) => (t.sleepQuality ? t.sleepQuality * 10 : null))

  trendChart.setOption({
    grid: { left: 8, right: 12, top: 26, bottom: 4, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(31,35,51,0.9)',
      borderWidth: 0,
      padding: [8, 12],
      textStyle: { color: '#fff', fontSize: 12 },
      formatter: (params) => {
        const idx = params[0]?.dataIndex
        const item = trend[idx] || {}
        const lines = [`<b>${item.date}</b>`]
        if (item.moodScore != null) lines.push(`情绪 ${item.moodScore}/10`)
        if (item.sleepQuality != null) lines.push(`睡眠 ${item.sleepQuality}/5`)
        if (item.stressLevel != null) lines.push(`压力 ${item.stressLevel}/5`)
        if (!item.moodScore) lines.push('这天没有记录')
        return lines.join('<br/>')
      }
    },
    legend: {
      right: 0,
      top: 0,
      icon: 'roundRect',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: '#7b8394', fontSize: 11 }
    },
    xAxis: {
      type: 'category',
      data: dates,
      boundaryGap: false,
      axisLine: { lineStyle: { color: '#eef0f6' } },
      axisTick: { show: false },
      axisLabel: { color: '#a9b0bd', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 10,
      splitLine: { lineStyle: { color: '#f4f5fa' } },
      axisLabel: { color: '#a9b0bd', fontSize: 11, formatter: '{value}' }
    },
    series: [
      {
        name: '情绪',
        type: 'line',
        smooth: 0.35,
        data: mood,
        connectNulls: false,
        symbol: 'circle',
        symbolSize: 6,
        showSymbol: mood.filter((v) => v != null).length <= 14,
        lineStyle: { width: 2.4, color: '#5b9a72' },
        itemStyle: { color: '#5b9a72', borderWidth: 2, borderColor: '#fff' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(91,154,114,0.24)' },
            { offset: 1, color: 'rgba(91,154,114,0.01)' }
          ])
        }
      },
      {
        name: '睡眠',
        type: 'line',
        smooth: 0.35,
        data: sleep,
        connectNulls: false,
        symbol: 'none',
        lineStyle: { width: 1.6, color: '#4a8fe0', type: 'dashed' }
      }
    ]
  })
}

// ---------------- 生命周期 ----------------
const onResize = () => {
  isMobile.value = window.innerWidth < 900
  trendChart?.resize()
}

onMounted(async () => {
  await loadDiaries()
  await loadOverview()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  trendChart?.dispose()
  trendChart = null
})
</script>

<style scoped>
.diary {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--bg-page);
}

.diary-scroll {
  max-width: 1180px;
  margin: 0 auto;
  padding: 28px 24px 48px;
}

/* ---------- 页头 ---------- */
.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 22px;
  flex-wrap: wrap;
}

.head-left h1 {
  font-size: 26px;
  font-weight: 780;
  letter-spacing: -0.3px;
  margin-bottom: 6px;
}

.head-left p {
  font-size: 13.5px;
  color: var(--text-secondary);
}

.head-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.streak {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.streak-num {
  font-size: 24px;
  font-weight: 800;
  background: var(--brand-gradient);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  line-height: 1.1;
}

.streak-label {
  font-size: 11.5px;
  color: var(--text-placeholder);
}

/* ---------- 统计卡 ---------- */
.stat-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 18px;
}

.stat-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 16px 18px;
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-xs);
  transition: transform 0.2s, box-shadow 0.2s;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

.stat-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}

.stat-value {
  font-size: 21px;
  font-weight: 780;
  color: var(--text-primary);
  line-height: 1.2;
  letter-spacing: -0.4px;
}

.stat-unit {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-placeholder);
  margin-left: 2px;
}

.stat-label {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 2px;
}

.stat-trend {
  position: absolute;
  top: 14px;
  right: 14px;
  display: flex;
  align-items: center;
  gap: 1px;
  font-size: 11.5px;
  font-weight: 600;
  padding: 1px 7px;
  border-radius: 99px;
}

.stat-trend.up {
  color: #2fa86a;
  background: #eefaf3;
}

.stat-trend.down {
  color: #d2683f;
  background: #fff4ee;
}

/* ---------- 卡片通用 ---------- */
.card {
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  padding: 22px 24px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
}

.card-head h3 {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-sub {
  font-size: 12px;
  color: var(--text-placeholder);
}

/* ---------- 主体布局 ---------- */
.main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 0.85fr);
  gap: 16px;
  align-items: start;
}

/* ---------- 表单 ---------- */
.field {
  margin-bottom: 20px;
}

.field-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.field-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-regular);
  margin-bottom: 10px;
}

.field-hint {
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-placeholder);
}

.mood-faces {
  display: grid;
  grid-template-columns: repeat(10, 1fr);
  gap: 5px;
}

.face {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 8px 2px 6px;
  border-radius: 10px;
  border: 1.5px solid transparent;
  background: #f8f9fd;
  cursor: pointer;
  transition: all 0.18s;
  font-family: inherit;
}

.face:hover {
  background: var(--brand-50);
  transform: translateY(-2px);
}

.face.active {
  border-color: var(--brand-400);
  background: #fff;
  box-shadow: 0 5px 14px rgba(91, 154, 114, 0.18);
}

.face-emoji {
  font-size: 18px;
  line-height: 1.2;
  filter: grayscale(0.35);
  transition: filter 0.18s;
}

.face.active .face-emoji {
  filter: none;
}

.face-score {
  font-size: 10px;
  color: var(--text-placeholder);
}

.face.active .face-score {
  color: var(--brand-600);
  font-weight: 700;
}

.chip-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 7px 13px;
  border-radius: 99px;
  border: 1px solid var(--border-color);
  background: #fff;
  color: var(--text-regular);
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s;
}

.chip:hover {
  border-color: var(--brand-300);
  color: var(--brand-600);
}

.chip.active {
  border-color: var(--brand-400);
  background: var(--brand-50);
  color: var(--brand-600);
  font-weight: 600;
}

.field-quick {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.quick-tag {
  font-size: 11.5px;
  color: var(--text-secondary);
  background: #f6f7fb;
  padding: 3px 9px;
  border-radius: 99px;
  cursor: pointer;
  transition: all 0.18s;
}

.quick-tag:hover {
  background: var(--brand-100);
  color: var(--brand-600);
}

.form-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding-top: 4px;
  border-top: 1px dashed var(--border-light);
  padding-top: 18px;
  flex-wrap: wrap;
}

.ai-note {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  color: var(--text-placeholder);
}

.save-btn {
  min-width: 132px;
  font-weight: 600;
}

/* ---------- 洞察卡 ---------- */
.side-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.insight-card {
  background: linear-gradient(165deg, #f8f6ff 0%, #ffffff 46%);
  border-color: #ece8fb;
}

.insight-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.insight-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: var(--brand-600);
  letter-spacing: 0.5px;
}

.spark {
  font-size: 14px;
}

.risk-tag {
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 99px;
  background: #fff0f0;
  color: #d9534f;
  font-weight: 600;
}

.risk-tag.medium {
  background: #fff8ec;
  color: #c98b4a;
}

.insight-summary {
  font-size: 19px;
  font-weight: 750;
  color: var(--text-primary);
  letter-spacing: -0.2px;
  margin-bottom: 14px;
}

.score-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.score-track {
  flex: 1;
  height: 7px;
  border-radius: 99px;
  background: #eef0f8;
  overflow: hidden;
}

.score-fill {
  height: 100%;
  border-radius: 99px;
  background: var(--brand-gradient);
  transition: width 0.8s cubic-bezier(0.22, 1, 0.36, 1);
}

.score-text {
  font-size: 13px;
  font-weight: 700;
  color: var(--brand-600);
}

.score-text small {
  font-weight: 500;
  color: var(--text-placeholder);
}

.keyword-row {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 13px;
}

.kw {
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 99px;
  background: #fff;
  border: 1px solid #e8e5f8;
  color: var(--brand-600);
}

.insight-analysis {
  font-size: 13.5px;
  line-height: 1.9;
  color: var(--text-regular);
  margin-bottom: 14px;
}

.suggestion-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 14px;
}

.suggestion {
  display: flex;
  gap: 9px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-regular);
}

.s-index {
  width: 18px;
  height: 18px;
  border-radius: 6px;
  background: var(--brand-100);
  color: var(--brand-600);
  font-size: 10.5px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 2px;
}

.encourage {
  font-size: 12.5px;
  color: var(--brand-600);
  background: #fff;
  border: 1px dashed #e0dcf7;
  border-radius: 10px;
  padding: 10px 13px;
  line-height: 1.7;
}

.insight-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
  font-size: 11px;
  color: var(--text-placeholder);
}

.refresh-insight {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  color: var(--brand-500);
  font-size: 11.5px;
  font-family: inherit;
  cursor: pointer;
  padding: 3px 6px;
  border-radius: 6px;
}

.refresh-insight:hover {
  background: var(--brand-50);
}

.spinning {
  animation: spin 0.9s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* 空洞察 */
.empty-insight {
  text-align: center;
  padding: 30px 24px;
}

.empty-icon {
  width: 46px;
  height: 46px;
  margin: 0 auto 14px;
  border-radius: 14px;
  background: var(--brand-gradient-soft);
  color: var(--brand-500);
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-insight h4 {
  font-size: 14px;
  font-weight: 650;
  color: var(--text-primary);
  margin-bottom: 6px;
}

.empty-insight > p {
  font-size: 12.5px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin-bottom: 16px;
}

.empty-tips {
  display: flex;
  flex-direction: column;
  gap: 8px;
  text-align: left;
}

.empty-tip {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-regular);
  background: #f8fbf9;
  border-radius: 9px;
  padding: 9px 12px;
}

.empty-tip .el-icon {
  color: #e0a24a;
  margin-top: 2px;
  flex-shrink: 0;
}

/* ---------- 图表 ---------- */
.chart-box {
  width: 100%;
  height: 200px;
}

.dist {
  border-top: 1px dashed var(--border-light);
  padding-top: 14px;
  margin-top: 8px;
}

.dist-title {
  font-size: 11.5px;
  color: var(--text-placeholder);
  margin-bottom: 9px;
}

.dist-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.dist-item {
  font-size: 11.5px;
  color: var(--text-regular);
  background: #f6f7fb;
  border-radius: 99px;
  padding: 3px 10px;
}

.dist-item b {
  color: var(--brand-600);
  margin-left: 3px;
}

/* ---------- 历史时间线 ---------- */
.history-card {
  margin-top: 16px;
}

.timeline {
  position: relative;
  padding-left: 22px;
}

.timeline::before {
  content: '';
  position: absolute;
  left: 5px;
  top: 8px;
  bottom: 8px;
  width: 2px;
  background: linear-gradient(180deg, #e8ebf7 0%, #f2f4fa 100%);
  border-radius: 2px;
}

.tl-item {
  position: relative;
  padding-bottom: 14px;
}

.tl-item:last-child {
  padding-bottom: 0;
}

.tl-dot {
  position: absolute;
  left: -22px;
  top: 18px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2.5px solid #fff;
  box-shadow: 0 0 0 1.5px var(--border-color);
}

.tl-card {
  border: 1px solid var(--border-light);
  border-radius: 13px;
  padding: 14px 16px;
  transition: all 0.2s;
  background: #fff;
}

.tl-card:hover {
  border-color: #e6e9f7;
  box-shadow: var(--shadow-sm);
}

.tl-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.tl-date {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.tl-date b {
  font-size: 13.5px;
  color: var(--text-primary);
}

.tl-date span {
  font-size: 11.5px;
  color: var(--text-placeholder);
}

.tl-moods {
  display: flex;
  gap: 7px;
  align-items: center;
  margin-left: auto;
}

.mood-pill {
  font-size: 11.5px;
  font-weight: 700;
  padding: 1px 9px;
  border-radius: 99px;
}

.more-btn {
  width: 24px;
  height: 24px;
  border: none;
  background: transparent;
  color: var(--text-placeholder);
  border-radius: 6px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.more-btn:hover {
  background: #f4f6fb;
}

.tl-meta {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  font-size: 11.5px;
  color: var(--text-placeholder);
  margin-bottom: 7px;
}

.tl-meta .trigger {
  color: #b08a5a;
}

.tl-content {
  font-size: 13px;
  line-height: 1.8;
  color: var(--text-regular);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.tl-insight {
  margin-top: 9px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--brand-600);
  background: #f8f7ff;
  border-radius: 8px;
  padding: 7px 11px;
}

.tl-insight-label {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.5px;
  margin-right: 6px;
  color: var(--brand-500);
}

.detail-insight .insight-summary {
  margin-bottom: 10px;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1100px) {
  .stat-row {
    grid-template-columns: repeat(2, 1fr);
  }
  .main-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .diary-scroll {
    padding: 20px 14px 40px;
  }
  .mood-faces {
    grid-template-columns: repeat(5, 1fr);
  }
  .field-row {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
