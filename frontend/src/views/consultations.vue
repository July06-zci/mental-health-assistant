<template>
    <div class="admin-consultations">
        <PageHead title="咨询记录" desc="查看用户与 AI 的对话历史，可展开完整记录或删除会话">
            <template #buttons>
                <el-button :icon="Refresh" @click="load(1)">刷新</el-button>
            </template>
        </PageHead>

        <div class="table-card">
            <el-table :data="tableData" style="width: 100%" v-loading="loading" row-key="id">
                <el-table-column label="用户" width="200">
                    <template #default="scope">
                        <div class="user-cell">
                            <span class="avatar"><img :src="userAvatarUrl(scope.row.userAvatar)" alt="" /></span>
                            <div class="u-info">
                                <span class="u-name">{{ scope.row.userNickname || '匿名用户' }}</span>
                                <span class="u-id">ID {{ scope.row.userId ?? '—' }}</span>
                            </div>
                        </div>
                    </template>
                </el-table-column>

                <el-table-column label="会话" min-width="320">
                    <template #default="scope">
                        <div class="session-cell">
                            <span class="s-title">{{ scope.row.sessionTitle || '未命名会话' }}</span>
                            <span class="s-preview">{{ scope.row.lastMessageContent || '暂无内容' }}</span>
                        </div>
                    </template>
                </el-table-column>

                <el-table-column label="消息数" width="100" align="center">
                    <template #default="scope">
                        <span class="count">{{ scope.row.messageCount ?? 0 }}</span>
                    </template>
                </el-table-column>

                <el-table-column label="最近活跃" width="170">
                    <template #default="scope">{{ formatTime(scope.row.lastMessageTime) }}</template>
                </el-table-column>

                <el-table-column label="操作" width="160" fixed="right">
                    <template #default="scope">
                        <el-button type="primary" link @click="viewSessionDetail(scope.row)">查看对话</el-button>
                        <el-button type="danger" link @click="handleDelete(scope.row)">删除</el-button>
                    </template>
                </el-table-column>

                <template #empty>
                    <div class="empty">暂无咨询记录</div>
                </template>
            </el-table>

            <div class="pager">
                <el-pagination :page-size="pagination.size" :current-page="pagination.currentPage"
                    layout="total, prev, pager, next" :total="pagination.total" @current-change="handleChange" />
            </div>
        </div>

        <el-dialog v-model="showDetailDialog" width="760px" :close-on-click-modal="false" class="session-dialog"
            title="咨询会话详情">
            <div class="detail-head">
                <div class="head-user">
                    <span class="avatar big"><img :src="userAvatarUrl(sessionDetail.userAvatar)" alt="" /></span>
                    <div>
                        <p class="h-name">{{ sessionDetail.userNickname || '匿名用户' }}</p>
                        <p class="h-sub">{{ sessionDetail.sessionTitle || '未命名会话' }}</p>
                    </div>
                </div>
                <div class="head-meta">
                    <div><span>开始时间</span><b>{{ formatTime(sessionDetail.startedAt) }}</b></div>
                    <div><span>消息数</span><b>{{ sessionDetail.messageCount ?? sessionMessages.length }}</b></div>
                </div>
            </div>

            <div class="message-list" v-loading="loadingMessages">
                <div v-for="message in sessionMessages" :key="message.id" class="msg" :class="message.senderType === 1 ? 'mine' : 'ai'">
                    <div class="msg-avatar">
                        <img :src="message.senderType === 1 ? userAvatarUrl(sessionDetail.userAvatar) : brandLogo" alt="" />
                    </div>
                    <div class="msg-body">
                        <div class="msg-meta">
                            <span>{{ message.senderType === 1 ? '用户' : 'AI 助手' }}</span>
                            <span>{{ formatTime(message.createdAt) }}</span>
                        </div>
                        <div class="msg-bubble">{{ message.content }}</div>
                    </div>
                </div>
                <el-empty v-if="!loadingMessages && !sessionMessages.length" description="该会话暂无消息" :image-size="80" />
            </div>

            <template #footer>
                <el-button @click="showDetailDialog = false">关闭</el-button>
            </template>
        </el-dialog>
    </div>
</template>

<script setup>
import { onMounted, ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import PageHead from '@/components/PageHead.vue'
import { getConsultationsPage, getSessionDetail, deleteConsultationSession } from '@/api/admin'
import { formatTime } from '@/utils/markdown'
import { resolveFile } from '@/config'
import defaultUserAvatar from '@/assets/img/user-picture.jpg'
import brandLogo from '@/assets/img/logo-xinyu-core.jpg'

/** 用户头像：上传过就用本人头像，否则用统一的默认青蛙头像 */
const userAvatarUrl = (avatar) => (avatar ? resolveFile(avatar) : defaultUserAvatar)

const tableData = ref([])
const loading = ref(false)

const pagination = reactive({
    currentPage: 1,
    size: 10,
    total: 0
})

const sessionDetail = ref({})
const sessionMessages = ref([])
const loadingMessages = ref(false)
const showDetailDialog = ref(false)

const load = async (page = pagination.currentPage) => {
    pagination.currentPage = page
    loading.value = true
    try {
        const { records, total } = await getConsultationsPage(pagination)
        tableData.value = records || []
        pagination.total = total || 0
    } finally {
        loading.value = false
    }
}

const viewSessionDetail = async (row) => {
    sessionDetail.value = row
    sessionMessages.value = []
    showDetailDialog.value = true
    loadingMessages.value = true
    try {
        const res = await getSessionDetail(row.id)
        sessionMessages.value = res || []
    } finally {
        loadingMessages.value = false
    }
}

const handleDelete = (row) => {
    ElMessageBox.confirm(`确定删除「${row.sessionTitle || '该会话'}」吗？会话内消息将一并删除。`, '确认删除', {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
    }).then(async () => {
        await deleteConsultationSession(row.id)
        ElMessage.success('已删除')
        load()
    }).catch(() => { })
}

const handleChange = (page) => load(page)

onMounted(() => load(1))
</script>

<style lang="scss" scoped>
.admin-consultations {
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

        &.big {
            width: 40px;
            height: 40px;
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
        }

        .u-id {
            font-size: 11.5px;
            color: #a8adbb;
        }
    }
}

.session-cell {
    display: flex;
    flex-direction: column;
    min-width: 0;

    .s-title {
        font-size: 13.5px;
        color: #26293a;
        font-weight: 550;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
    }

    .s-preview {
        font-size: 12px;
        color: #a8adbb;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        max-width: 420px;
    }
}

.count {
    display: inline-block;
    min-width: 28px;
    padding: 1px 8px;
    border-radius: 999px;
    font-size: 12px;
    color: #5b9a72;
    background: rgba(91, 154, 114, 0.1);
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

// 详情弹窗
.detail-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 14px 16px;
    border-radius: 12px;
    background: linear-gradient(135deg, rgba(91, 154, 114, 0.08), rgba(143, 191, 159, 0.06));
    margin-bottom: 14px;

    .head-user {
        display: flex;
        align-items: center;
        gap: 10px;

        .avatar {
            flex: none;
            width: 40px;
            height: 40px;
            border-radius: 50%;
            overflow: hidden;
            display: inline-flex;
            background: #eef4ef;

            img {
                width: 100%;
                height: 100%;
                object-fit: cover;
                display: block;
            }
        }

        .h-name {
            margin: 0;
            font-size: 14px;
            font-weight: 600;
            color: #1f2437;
        }

        .h-sub {
            margin: 2px 0 0;
            font-size: 12px;
            color: #8b90a0;
        }
    }

    .head-meta {
        display: flex;
        gap: 22px;

        div {
            display: flex;
            flex-direction: column;
            align-items: flex-end;

            span {
                font-size: 11px;
                color: #9aa0b0;
            }

            b {
                font-size: 13px;
                color: #1f2437;
                font-weight: 600;
            }
        }
    }
}

.message-list {
    max-height: 52vh;
    overflow-y: auto;
    padding: 4px 2px;
    display: flex;
    flex-direction: column;
    gap: 16px;

    .msg {
        display: flex;
        gap: 10px;

        .msg-avatar {
            flex: none;
            width: 32px;
            height: 32px;
            border-radius: 10px;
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

        &.ai .msg-avatar {
            background: #f2f5f7;
        }

        .msg-body {
            max-width: 78%;
        }

        .msg-meta {
            display: flex;
            gap: 8px;
            font-size: 11.5px;
            color: #a8adbb;
            margin-bottom: 4px;
        }

        .msg-bubble {
            padding: 10px 13px;
            border-radius: 12px;
            font-size: 13.5px;
            line-height: 1.7;
            color: #2c3040;
            background: #f4f7f4;
            white-space: pre-wrap;
            word-break: break-word;
        }

        &.mine {
            flex-direction: row-reverse;

            .msg-meta {
                justify-content: flex-end;
            }

            .msg-bubble {
                color: #fff;
                background: linear-gradient(135deg, #5b9a72, #7db38f);
            }
        }
    }
}
</style>
