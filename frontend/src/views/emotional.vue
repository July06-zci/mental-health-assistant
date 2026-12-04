<template>
    <div class="admin-emotional">
        <PageHead title="情绪日志" desc="查看用户每日情绪打卡记录与 AI 解读结果">
            <template #buttons>
                <el-button :icon="Refresh" @click="handleSearch(lastQuery)">刷新</el-button>
            </template>
        </PageHead>

        <TableSearch :formItem="formItem" @search="handleSearch" />

        <div class="table-card">
            <el-table :data="tableData" style="width:100%" v-loading="loading" row-key="id">
                <el-table-column label="用户" width="190">
                    <template #default="scope">
                        <div class="user-cell">
                            <span class="avatar"><img :src="userAvatarUrl(scope.row.avatar)" alt="" /></span>
                            <div class="u-info">
                                <span class="u-name">{{ scope.row.nickname || scope.row.username || '匿名用户' }}</span>
                                <span class="u-id">ID {{ scope.row.userId }}</span>
                            </div>
                        </div>
                    </template>
                </el-table-column>

                <el-table-column prop="diaryDate" label="记录日期" width="120" />

                <el-table-column label="心情" width="180">
                    <template #default="scope">
                        <div class="mood-cell">
                            <span class="mood-emoji">{{ moodEmoji(scope.row.moodScore) }}</span>
                            <div class="mood-bar">
                                <i :style="{ width: (scope.row.moodScore || 0) * 10 + '%', background: moodColor(scope.row.moodScore) }"></i>
                            </div>
                            <span class="mood-num">{{ scope.row.moodScore }}/10</span>
                        </div>
                    </template>
                </el-table-column>

                <el-table-column label="主要情绪" width="110">
                    <template #default="scope">
                        <span class="chip" v-if="scope.row.dominantEmotion">{{ scope.row.dominantEmotion }}</span>
                        <span v-else class="muted">—</span>
                    </template>
                </el-table-column>

                <el-table-column label="睡眠 / 压力" width="130">
                    <template #default="scope">
                        <div class="metric">
                            <span>睡 {{ scope.row.sleepQuality ?? '-' }}/5</span>
                            <span>压 {{ scope.row.stressLevel ?? '-' }}/5</span>
                        </div>
                    </template>
                </el-table-column>

                <el-table-column label="日记内容" min-width="240">
                    <template #default="scope">
                        <span class="content-preview">{{ scope.row.diaryContent || '—' }}</span>
                    </template>
                </el-table-column>

                <el-table-column label="操作" width="140" fixed="right">
                    <template #default="scope">
                        <el-button @click="viewSessionDetail(scope.row)" link type="primary">详情</el-button>
                        <el-button @click="handleDelete(scope.row)" link type="danger">删除</el-button>
                    </template>
                </el-table-column>

                <template #empty>
                    <div class="empty">暂无情绪记录</div>
                </template>
            </el-table>

            <div class="pager">
                <el-pagination :page-size="pagination.size" :current-page="pagination.currentPage"
                    layout="total, prev, pager, next" :total="pagination.total" @current-change="handleChange" />
            </div>
        </div>

        <el-dialog v-model="detailDialogVisible" width="720px" :close-on-click-modal="false" title="情绪日志详情">
            <div v-if="currentDetail" class="detail-body">
                <div class="detail-hero" :style="{ background: moodGradient(currentDetail.moodScore) }">
                    <div class="hero-emoji">{{ moodEmoji(currentDetail.moodScore) }}</div>
                    <div class="hero-text">
                        <p class="hero-date">{{ currentDetail.diaryDate }} · {{ currentDetail.nickname || currentDetail.username }}</p>
                        <p class="hero-mood">{{ currentDetail.dominantEmotion || moodText(currentDetail.moodScore) }}</p>
                        <p class="hero-sub">心情评分 {{ currentDetail.moodScore }} / 10</p>
                    </div>
                </div>

                <div class="metric-grid">
                    <div class="metric-card">
                        <span class="m-label">睡眠质量</span>
                        <el-rate :model-value="currentDetail.sleepQuality" :max="5" disabled />
                    </div>
                    <div class="metric-card">
                        <span class="m-label">压力水平</span>
                        <el-rate :model-value="currentDetail.stressLevel" :max="5" disabled :colors="['#3ec7a5', '#f0b54b', '#f56c6c']" />
                    </div>
                    <div class="metric-card wide">
                        <span class="m-label">触发因素</span>
                        <div class="tags">
                            <span class="chip" v-for="t in triggerList(currentDetail.emotionTriggers)" :key="t">{{ t }}</span>
                            <span v-if="!triggerList(currentDetail.emotionTriggers).length" class="muted">无</span>
                        </div>
                    </div>
                </div>

                <section class="block">
                    <h4>日记内容</h4>
                    <p class="block-text">{{ currentDetail.diaryContent || '用户未填写内容' }}</p>
                </section>

                <section class="block ai" v-if="hasAi">
                    <header class="block-head">
                        <h4>AI 情绪解读</h4>
                        <span class="risk" :class="riskClass(aiData.riskLevel)">{{ riskText(aiData.riskLevel) }}</span>
                    </header>
                    <p class="ai-summary" v-if="aiData.summary">{{ aiData.summary }}</p>
                    <div class="ai-score" v-if="aiData.score != null">
                        <span>关怀指数</span>
                        <el-progress :percentage="Number(aiData.score) || 0" :stroke-width="10"
                            :color="scoreColor(aiData.score)" :show-text="false" />
                        <b>{{ aiData.score }}</b>
                    </div>
                    <div class="tags" v-if="aiData.keywords?.length">
                        <span class="chip soft" v-for="k in aiData.keywords" :key="k">{{ k }}</span>
                    </div>
                    <p class="block-text" v-if="aiData.analysis">{{ aiData.analysis }}</p>
                    <ul class="suggest-list" v-if="aiData.suggestions?.length">
                        <li v-for="(s, i) in aiData.suggestions" :key="i">{{ s }}</li>
                    </ul>
                    <p class="encourage" v-if="aiData.encouragement">{{ aiData.encouragement }}</p>
                </section>
                <section class="block" v-else>
                    <h4>AI 情绪解读</h4>
                    <p class="block-text muted">该记录暂无 AI 解读（可能生成失败或为历史数据）</p>
                </section>

                <p class="time-foot">创建于 {{ formatTime(currentDetail.createdAt) }}</p>
            </div>

            <template #footer>
                <el-button @click="detailDialogVisible = false">关闭</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { computed, ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { getEmotionalPage, deleteEmotional } from '@/api/admin'
import PageHead from '@/components/PageHead.vue'
import TableSearch from '@/components/TableSearch.vue'
import { formatTime } from '@/utils/markdown'
import { resolveFile } from '@/config'
import defaultUserAvatar from '@/assets/img/user-picture.jpg'

/** 用户头像：上传过就用本人头像，否则用统一的默认青蛙头像 */
const userAvatarUrl = (avatar) => (avatar ? resolveFile(avatar) : defaultUserAvatar)

const formItem = ref([
    { comp: 'input', prop: 'userId', label: '用户ID', placeholder: '请输入用户ID' },
    {
        comp: 'select', prop: 'moodScoreRange', label: '情绪评分', placeholder: '请选择评分范围', options: [
            { label: '低分（1-3分）', value: '1-3' },
            { label: '中分（4-6分）', value: '4-6' },
            { label: '高分（7-10分）', value: '7-10' }
        ]
    }
])

const tableData = ref([])
const loading = ref(false)
const lastQuery = ref({})

const pagination = reactive({
    currentPage: 1,
    size: 10,
    total: 0
})

const handleChange = (page) => {
    pagination.currentPage = page
    handleSearch(lastQuery.value)
}

const handleSearch = async (formData = {}) => {
    lastQuery.value = { ...formData }
    loading.value = true
    try {
        const { records, total } = await getEmotionalPage({
            currentPage: pagination.currentPage,
            size: pagination.size,
            ...lastQuery.value
        })
        tableData.value = records || []
        pagination.total = total || 0
    } finally {
        loading.value = false
    }
}

// ---------- 详情 ----------
const aiData = ref({})
const detailDialogVisible = ref(false)
const currentDetail = ref(null)

const hasAi = computed(() => {
    const a = aiData.value || {}
    return !!(a.summary || a.analysis || a.score != null || a.suggestions?.length)
})

const parseAi = (raw) => {
    if (!raw) return {}
    if (typeof raw === 'object') return raw
    try {
        return JSON.parse(raw) || {}
    } catch {
        return {}
    }
}

const viewSessionDetail = (row) => {
    currentDetail.value = row
    aiData.value = parseAi(row.aiEmotionAnalysis)
    detailDialogVisible.value = true
}

const handleDelete = (row) => {
    ElMessageBox.confirm(`确认删除 ${row.nickname || row.username || '该用户'} 在 ${row.diaryDate} 的记录吗？`, '删除确认', {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
    }).then(async () => {
        await deleteEmotional(row.id)
        ElMessage.success('已删除')
        handleSearch(lastQuery.value)
    }).catch(() => { })
}

onMounted(() => handleSearch({}))

// ---------- 展示辅助 ----------
const emojiMap = { 1: '😖', 2: '😣', 3: '😔', 4: '😕', 5: '😐', 6: '🙂', 7: '😊', 8: '😄', 9: '😁', 10: '🤩' }
const moodEmoji = (score) => emojiMap[Math.min(10, Math.max(1, Number(score) || 5))]

const moodText = (score) => {
    const n = Number(score) || 5
    if (n <= 3) return '状态偏低'
    if (n <= 6) return '情绪平稳'
    if (n <= 8) return '状态不错'
    return '心情很好'
}

const moodColor = (score) => {
    const n = Number(score) || 5
    if (n <= 3) return '#f56c6c'
    if (n <= 6) return '#f0b54b'
    return '#3ec7a5'
}

const moodGradient = (score) => {
    const c = moodColor(score)
    return `linear-gradient(135deg, ${c}22, ${c}0a)`
}

const triggerList = (raw) => {
    if (!raw) return []
    return String(raw).split(/[,，、\s]+/).filter(Boolean).slice(0, 6)
}

const riskText = (level) => ({
    LOW: '低风险',
    MEDIUM: '需关注',
    HIGH: '需人工介入'
}[String(level || '').toUpperCase()] || '未评估')

const riskClass = (level) => ({
    LOW: 'low',
    MEDIUM: 'mid',
    HIGH: 'high'
}[String(level || '').toUpperCase()] || 'low')

const scoreColor = (score) => {
    const n = Number(score) || 0
    if (n >= 70) return '#3ec7a5'
    if (n >= 45) return '#f0b54b'
    return '#f56c6c'
}
</script>

<style lang="scss" scoped>
.admin-emotional {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.table-card {
    background: #fff;
    border: 1px solid #e8efe9;
    border-radius: 14px;
    padding: 6px 6px 0;

    :deep(.el-table th.el-table__cell) {
        background: #f6faf7;
        color: #6b7080;
        font-weight: 600;
        font-size: 12.5px;
    }

    :deep(.el-table td.el-table__cell) {
        border-bottom: 1px solid #f2f6f3;
    }
}

.user-cell {
    display: flex;
    align-items: center;
    gap: 10px;

    .avatar {
        flex: none;
        width: 34px;
        height: 34px;
        border-radius: 50%;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        overflow: hidden;
        background: #eef4ef;

        img {
            width: 100%;
            height: 100%;
            object-fit: cover;
            display: block;
        }
    }

    .u-info {
        min-width: 0;
        display: flex;
        flex-direction: column;

        .u-name {
            font-size: 13.5px;
            color: #26293a;
            font-weight: 550;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
        }

        .u-id {
            font-size: 11.5px;
            color: #a8adbb;
        }
    }
}

.mood-cell {
    display: flex;
    align-items: center;
    gap: 8px;

    .mood-emoji {
        font-size: 16px;
        line-height: 1;
    }

    .mood-bar {
        flex: 1;
        height: 6px;
        border-radius: 99px;
        background: #f0f1f7;
        overflow: hidden;

        i {
            display: block;
            height: 100%;
            border-radius: 99px;
            transition: width 0.3s ease;
        }
    }

    .mood-num {
        font-size: 11.5px;
        color: #9aa0b0;
        white-space: nowrap;
    }
}

.metric {
    display: flex;
    flex-direction: column;
    font-size: 12px;
    color: #6b7080;
    line-height: 1.6;
}

.content-preview {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    font-size: 12.5px;
    color: #6b7080;
    line-height: 1.6;
}

.chip {
    display: inline-block;
    padding: 2px 9px;
    font-size: 12px;
    border-radius: 999px;
    color: #5b9a72;
    background: rgba(91, 154, 114, 0.09);
    margin-right: 6px;

    &.soft {
        color: #6b7080;
        background: #f4f5fa;
    }
}

.muted {
    color: #b0b5c3;
    font-size: 12.5px;
}

.empty {
    padding: 36px 0;
    text-align: center;
    color: #a8adbb;
    font-size: 13px;
}

.pager {
    display: flex;
    justify-content: flex-end;
    padding: 14px 10px;
}

// ---------- 弹窗 ----------
.detail-body {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.detail-hero {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 18px;
    border-radius: 14px;

    .hero-emoji {
        font-size: 38px;
        line-height: 1;
    }

    .hero-text {
        .hero-date {
            margin: 0;
            font-size: 12px;
            color: #8b90a0;
        }

        .hero-mood {
            margin: 3px 0 0;
            font-size: 18px;
            font-weight: 650;
            color: #1f2437;
        }

        .hero-sub {
            margin: 2px 0 0;
            font-size: 12px;
            color: #8b90a0;
        }
    }
}

.metric-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;

    .metric-card {
        border: 1px solid #e8efe9;
        border-radius: 12px;
        padding: 12px 14px;
        display: flex;
        flex-direction: column;
        gap: 6px;

        &.wide {
            grid-column: span 2;
        }

        .m-label {
            font-size: 12px;
            color: #9aa0b0;
        }
    }
}

.block {
    border: 1px solid #e8efe9;
    border-radius: 12px;
    padding: 14px 16px;

    &.ai {
        background: linear-gradient(180deg, #fafbff, #ffffff);
        border-color: #ebeefc;
    }

    h4 {
        margin: 0 0 8px;
        font-size: 13.5px;
        font-weight: 650;
        color: #1f2437;
    }

    .block-head {
        display: flex;
        align-items: center;
        justify-content: space-between;

        h4 {
            margin-bottom: 0;
        }
    }

    .ai-summary {
        margin: 10px 0 0;
        font-size: 15px;
        font-weight: 600;
        color: #4b4f8c;
    }

    .ai-score {
        display: flex;
        align-items: center;
        gap: 10px;
        margin: 12px 0;

        span {
            font-size: 12px;
            color: #9aa0b0;
            white-space: nowrap;
        }

        :deep(.el-progress) {
            flex: 1;
        }

        b {
            font-size: 13px;
            color: #1f2437;
        }
    }

    .block-text {
        margin: 10px 0 0;
        font-size: 13px;
        line-height: 1.8;
        color: #4b5060;
        white-space: pre-wrap;
    }

    .suggest-list {
        margin: 10px 0 0;
        padding-left: 18px;

        li {
            font-size: 13px;
            line-height: 1.8;
            color: #4b5060;
        }
    }

    .encourage {
        margin: 12px 0 0;
        padding: 10px 12px;
        border-radius: 10px;
        font-size: 13px;
        color: #5b9a72;
        background: rgba(91, 154, 114, 0.07);
    }

    .risk {
        font-size: 11.5px;
        padding: 2px 9px;
        border-radius: 999px;

        &.low {
            color: #2fae8e;
            background: rgba(62, 199, 165, 0.12);
        }

        &.mid {
            color: #d99433;
            background: rgba(240, 181, 75, 0.15);
        }

        &.high {
            color: #e1544f;
            background: rgba(245, 108, 108, 0.12);
        }
    }
}

.time-foot {
    margin: 0;
    font-size: 11.5px;
    color: #b0b5c3;
    text-align: right;
}
</style>
