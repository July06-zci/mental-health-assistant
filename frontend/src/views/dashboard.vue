<template>
    <div class="dashboard" v-loading="loading" element-loading-background="rgba(246,247,251,0.6)">
        <!-- 顶部统计卡 -->
        <div class="stat-grid">
            <div class="stat-card" v-for="item in statCards" :key="item.label">
                <div class="stat-top">
                    <span class="stat-icon" :style="{ background: item.bg, color: item.color }">
                        <el-icon>
                            <component :is="item.icon" />
                        </el-icon>
                    </span>
                    <span class="stat-label">{{ item.label }}</span>
                </div>
                <p class="stat-value">{{ item.value ?? '-' }}</p>
                <p class="stat-foot" :class="item.tone">{{ item.foot }}</p>
            </div>
        </div>

        <!-- 图表区 -->
        <div class="chart-grid">
            <section class="panel">
                <header class="panel-head">
                    <div>
                        <h3>情绪趋势分析</h3>
                        <p>最近 7 天用户情绪评分与记录量</p>
                    </div>
                    <span class="panel-tag">双轴</span>
                </header>
                <div class="chart" ref="emotionChartRef"></div>
            </section>

            <section class="panel">
                <header class="panel-head">
                    <div>
                        <h3>咨询会话统计</h3>
                        <p>每日新建会话数量</p>
                    </div>
                    <div class="mini-stats">
                        <div class="mini-item">
                            <span>总会话</span>
                            <b>{{ overview.consultationStats?.totalSessions ?? 0 }}</b>
                        </div>
                        <div class="mini-item">
                            <span>平均时长</span>
                            <b>{{ overview.consultationStats?.avgDurationMinutes ?? 0 }}<i>分钟</i></b>
                        </div>
                    </div>
                </header>
                <div class="chart" ref="consultationChartRef"></div>
            </section>
        </div>

        <section class="panel">
            <header class="panel-head">
                <div>
                    <h3>用户活跃度趋势</h3>
                    <p>按自然日统计的活跃用户数</p>
                </div>
            </header>
            <div class="chart chart-wide" ref="UserActiveChartRef"></div>
        </section>
    </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, shallowRef } from 'vue'
import * as echarts from 'echarts'
import { getAnalyticsOverView } from '@/api/admin'

const loading = ref(false)
const overview = ref({})

const emotionChartRef = ref(null)
const consultationChartRef = ref(null)
const UserActiveChartRef = ref(null)
const charts = shallowRef([])

const BRAND = '#5b9a72'
const BRAND_SOFT = '#c8e0cf'
const MINT = '#3ec7a5'

const grid = { left: 12, right: 12, top: 28, bottom: 8, containLabel: true }
const axisLabel = { color: '#9aa0b0', fontSize: 11 }
const splitLine = { lineStyle: { color: '#f0f1f7' } }
const tooltipStyle = {
    backgroundColor: '#ffffff',
    borderColor: '#eceefa',
    borderWidth: 1,
    textStyle: { color: '#3d4457', fontSize: 12 },
    extraCssText: 'box-shadow: 0 12px 28px -12px rgba(24,28,50,.28); border-radius: 10px;'
}

const statCards = computed(() => {
    const s = overview.value.systemOverview || {}
    return [
        {
            label: '总用户数',
            value: s.totalUsers ?? 0,
            foot: `活跃用户 ${s.activeUsers ?? 0} 人`,
            icon: 'User',
            color: '#5b9a72',
            bg: 'rgba(91,154,114,.12)',
            tone: 'muted'
        },
        {
            label: '情绪日志',
            value: s.totalDiaries ?? 0,
            foot: `今日新增 ${s.totalNewDiaries ?? 0} 条`,
            icon: 'Notebook',
            color: '#3ec7a5',
            bg: 'rgba(62,199,165,.12)',
            tone: 'up'
        },
        {
            label: '咨询会话',
            value: s.totalSessions ?? 0,
            foot: `今日新增 ${s.totalNewSessions ?? 0} 场`,
            icon: 'ChatDotRound',
            color: '#f0934b',
            bg: 'rgba(240,147,75,.12)',
            tone: 'up'
        },
        {
            label: '情绪健康指数',
            value: s.avgMoodScore ?? 0,
            foot: scoreDesc(s.avgMoodScore),
            icon: 'Sunny',
            color: '#e06c9f',
            bg: 'rgba(224,108,159,.12)',
            tone: 'muted'
        }
    ]
})

function scoreDesc(score) {
    const n = Number(score || 0)
    if (!n) return '暂无数据'
    if (n >= 75) return '整体状态良好'
    if (n >= 55) return '整体平稳'
    if (n >= 35) return '需多关注用户情绪'
    return '偏低，建议人工介入'
}

function baseOption(extra) {
    return {
        tooltip: { trigger: 'axis', ...tooltipStyle },
        grid,
        ...extra
    }
}

function renderEmotion() {
    const list = overview.value.emotionTrend || []
    const chart = echarts.init(emotionChartRef.value)
    chart.setOption(
        baseOption({
            // 顶部留出图例空间，避免折线峰值和图例文字重叠
            grid: { ...grid, top: 48 },
            legend: { top: 0, right: 0, icon: 'roundRect', itemWidth: 10, itemHeight: 10, textStyle: { color: '#6b7080', fontSize: 11 } },
            xAxis: {
                type: 'category',
                data: list.map((i) => i.date?.slice(5)),
                boundaryGap: false,
                axisLine: { lineStyle: { color: '#e3ece5' } },
                axisTick: { show: false },
                axisLabel
            },
            yAxis: [
                { type: 'value', max: 100, name: '评分', nameTextStyle: axisLabel, axisLabel, splitLine },
                {
                    type: 'value',
                    name: '记录',
                    nameTextStyle: axisLabel,
                    axisLabel,
                    splitLine: { show: false },
                    minInterval: 1,
                    // 留出余量，让折线不顶着绘图区上沿
                    max: (v) => Math.max(3, Math.ceil((v.max || 0) + 1))
                }
            ],
            series: [
                {
                    name: '平均情绪评分',
                    type: 'line',
                    smooth: true,
                    showSymbol: false,
                    data: list.map((i) => i.avgMoodScore),
                    lineStyle: { width: 3, color: BRAND },
                    itemStyle: { color: BRAND },
                    areaStyle: {
                        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                            { offset: 0, color: 'rgba(91,154,114,.28)' },
                            { offset: 1, color: 'rgba(91,154,114,.02)' }
                        ])
                    }
                },
                {
                    name: '记录数量',
                    type: 'line',
                    yAxisIndex: 1,
                    smooth: true,
                    showSymbol: true,
                    symbolSize: 6,
                    data: list.map((i) => i.recordCount),
                    lineStyle: { width: 2, type: 'dashed', color: '#8fbf9f' },
                    itemStyle: { color: '#8fbf9f' }
                }
            ]
        })
    )
    return chart
}

function renderConsultation() {
    const list = overview.value.consultationStats?.dailyTrend || []
    const chart = echarts.init(consultationChartRef.value)
    chart.setOption(
        baseOption({
            xAxis: {
                type: 'category',
                data: list.map((i) => i.date?.slice(5)),
                axisLine: { lineStyle: { color: '#e3ece5' } },
                axisTick: { show: false },
                axisLabel
            },
            yAxis: { type: 'value', minInterval: 1, axisLabel, splitLine },
            series: [
                {
                    name: '咨询会话数量',
                    type: 'bar',
                    barWidth: '46%',
                    data: list.map((i) => i.consultationCount),
                    itemStyle: {
                        borderRadius: [8, 8, 0, 0],
                        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                            { offset: 0, color: '#7db38f' },
                            { offset: 1, color: 'rgba(125,179,143,.35)' }
                        ])
                    }
                }
            ]
        })
    )
    return chart
}

function renderUserActive() {
    const list = overview.value.userActiveStats?.dailyTrend || []
    const chart = echarts.init(UserActiveChartRef.value)
    chart.setOption(
        baseOption({
            xAxis: {
                type: 'category',
                boundaryGap: false,
                data: list.map((i) => i.date?.slice(5)),
                axisLine: { lineStyle: { color: '#e3ece5' } },
                axisTick: { show: false },
                axisLabel
            },
            yAxis: { type: 'value', minInterval: 1, axisLabel, splitLine },
            series: [
                {
                    name: '用户活跃度',
                    type: 'line',
                    smooth: true,
                    showSymbol: false,
                    data: list.map((i) => i.activeCount),
                    lineStyle: { width: 3, color: MINT },
                    itemStyle: { color: MINT },
                    areaStyle: {
                        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                            { offset: 0, color: 'rgba(62,199,165,.3)' },
                            { offset: 1, color: 'rgba(62,199,165,.02)' }
                        ])
                    }
                }
            ]
        })
    )
    return chart
}

function initCharts() {
    charts.value.forEach((c) => c?.dispose())
    charts.value = [renderEmotion(), renderConsultation(), renderUserActive()]
}

const handleResize = () => charts.value.forEach((c) => c?.resize())

onMounted(async () => {
    loading.value = true
    try {
        const res = await getAnalyticsOverView()
        overview.value = res || {}
        await nextTick()
        initCharts()
    } finally {
        loading.value = false
    }
    window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
    window.removeEventListener('resize', handleResize)
    charts.value.forEach((c) => c?.dispose())
    charts.value = []
})
</script>

<style lang="scss" scoped>
.dashboard {
    display: flex;
    flex-direction: column;
    gap: 18px;
}

.stat-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;

    @media (max-width: 1200px) {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

.stat-card {
    background: #fff;
    border: 1px solid #e8efe9;
    border-radius: 16px;
    padding: 18px;
    transition: box-shadow 0.2s ease, transform 0.2s ease;

    &:hover {
        transform: translateY(-2px);
        box-shadow: 0 14px 30px -18px rgba(28, 34, 66, 0.45);
    }

    .stat-top {
        display: flex;
        align-items: center;
        gap: 10px;
    }

    .stat-icon {
        width: 34px;
        height: 34px;
        border-radius: 10px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        font-size: 17px;
    }

    .stat-label {
        font-size: 13px;
        color: #6b7080;
    }

    .stat-value {
        margin: 12px 0 4px;
        font-size: 28px;
        font-weight: 700;
        letter-spacing: -0.5px;
        color: #1f2437;
        line-height: 1.1;
    }

    .stat-foot {
        margin: 0;
        font-size: 12px;
        color: #a0a5b4;
    }

    .stat-foot.up {
        color: #3ec7a5;
    }
}

.chart-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 18px;

    @media (max-width: 1200px) {
        grid-template-columns: 1fr;
    }
}

.panel {
    background: #fff;
    border: 1px solid #e8efe9;
    border-radius: 16px;
    padding: 16px 18px 12px;

    .panel-head {
        display: flex;
        align-items: flex-start;
        justify-content: space-between;
        gap: 12px;
        margin-bottom: 6px;

        h3 {
            margin: 0;
            font-size: 15px;
            font-weight: 650;
            color: #1f2437;
        }

        p {
            margin: 3px 0 0;
            font-size: 12px;
            color: #9aa0b0;
        }
    }

    .panel-tag {
        font-size: 11px;
        color: #5b9a72;
        background: rgba(91, 154, 114, 0.1);
        padding: 3px 8px;
        border-radius: 999px;
    }

    .mini-stats {
        display: flex;
        gap: 18px;

        .mini-item {
            display: flex;
            flex-direction: column;
            align-items: flex-end;

            span {
                font-size: 11px;
                color: #9aa0b0;
            }

            b {
                font-size: 16px;
                color: #1f2437;

                i {
                    font-size: 11px;
                    font-style: normal;
                    color: #9aa0b0;
                    margin-left: 2px;
                }
            }
        }
    }

    .chart {
        height: 280px;
    }

    .chart-wide {
        height: 300px;
    }
}
</style>
