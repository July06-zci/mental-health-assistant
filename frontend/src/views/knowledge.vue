<template>
    <div class="admin-knowledge">
        <PageHead title="知识文章" desc="维护知识库文章：编辑内容、发布、下线与删除">
            <template #buttons>
                <el-button type="primary" :icon="Plus" @click="handleEdit({})">新增文章</el-button>
            </template>
        </PageHead>

        <TableSearch :formItem="formItem" @search="handleSearch" />

        <div class="table-card">
            <el-table :data="tableData" style="width: 100%" v-loading="loading" row-key="id">
                <el-table-column label="文章标题" min-width="280" fixed="left">
                    <template #default="scope">
                        <div class="title-cell">
                            <span class="doc-ico">
                                <el-icon><Document /></el-icon>
                            </span>
                            <div class="title-text">
                                <span class="t">{{ scope.row.title || '未命名文章' }}</span>
                                <span class="s">{{ scope.row.summary || '—' }}</span>
                            </div>
                        </div>
                    </template>
                </el-table-column>

                <el-table-column label="分类" width="140">
                    <template #default="scope">
                        <span class="chip">{{ categoryMap[scope.row.category] || '未分类' }}</span>
                    </template>
                </el-table-column>

                <el-table-column label="状态" width="110">
                    <template #default="scope">
                        <span class="status" :class="statusClass(scope.row.status)">
                            {{ statusText(scope.row.status) }}
                        </span>
                    </template>
                </el-table-column>

                <el-table-column prop="authorName" label="作者" width="120">
                    <template #default="scope">{{ scope.row.authorName || '—' }}</template>
                </el-table-column>

                <el-table-column label="阅读量" width="100" align="right">
                    <template #default="scope">{{ scope.row.readCount ?? 0 }}</template>
                </el-table-column>

                <el-table-column label="更新时间" width="170">
                    <template #default="scope">{{ formatTime(scope.row.updatedAt) }}</template>
                </el-table-column>

                <el-table-column label="操作" width="220" fixed="right">
                    <template #default="scope">
                        <el-button @click="handleEdit(scope.row)" link type="primary">编辑</el-button>
                        <el-button v-if="scope.row.status === 0 || scope.row.status === 2" @click="handlePublish(scope.row)"
                            link type="success">发布</el-button>
                        <el-button v-if="scope.row.status === 1" @click="handleUnpublish(scope.row)" link
                            type="warning">下线</el-button>
                        <el-button @click="handleDelete(scope.row)" link type="danger">删除</el-button>
                    </template>
                </el-table-column>

                <template #empty>
                    <div class="empty">
                        <p>还没有文章，点击右上角「新增文章」开始创作</p>
                    </div>
                </template>
            </el-table>

            <div class="pager">
                <el-pagination :page-size="pagination.size" :current-page="pagination.currentPage"
                    layout="total, prev, pager, next" :total="pagination.total" @current-change="handleChange" />
            </div>
        </div>

        <ArticleDialog v-model:modelValue="dialogVisible" :categories="categories" :article="currentArticle"
            @success="handleSuccess" />
    </div>
</template>

<script setup>
import { onMounted, ref, reactive } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import PageHead from '@/components/PageHead.vue'
import TableSearch from '@/components/TableSearch.vue'
import { categoryTree, articlePage, getArticleDetail, changeArticleStatus, deleteArticle } from '@/api/admin'
import ArticleDialog from '@/components/ArticleDialog.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { formatTime } from '@/utils/markdown'

const tableData = ref([])
const loading = ref(false)

const formItem = ref([
    { comp: 'input', prop: 'title', label: '文章标题', placeholder: '请输入文章标题' },
    { comp: 'select', prop: 'category', label: '分类', placeholder: '请选择分类' },
    {
        comp: 'select', prop: 'status', label: '状态', placeholder: '请选择状态', options: [
            { label: '草稿', value: 0 },
            { label: '已发布', value: 1 },
            { label: '已下线', value: 2 }
        ]
    }
])

const statusText = (s) => ({ 0: '草稿', 1: '已发布', 2: '已下线' }[s] || '未知')
const statusClass = (s) => ({ 0: 'draft', 1: 'live', 2: 'offline' }[s] || 'draft')

//分页参数
const pagination = reactive({
    currentPage: 1,
    size: 10,
    total: 0
})

const lastQuery = ref({})

const handleSearch = async (formData = lastQuery.value) => {
    lastQuery.value = { ...formData }
    loading.value = true
    try {
        const { records, total } = await articlePage({
            current: pagination.currentPage,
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

//分页改变
const handleChange = (page) => {
    pagination.currentPage = page
    handleSearch()
}

//新增和编辑
const dialogVisible = ref(false)
const currentArticle = ref(null)
const handleSuccess = () => {
    dialogVisible.value = false
    handleSearch()
}
const handleEdit = (row) => {
    if (!row.id) {
        currentArticle.value = null
        dialogVisible.value = true
    } else {
        getArticleDetail(row.id).then(res => {
            currentArticle.value = res
            dialogVisible.value = true
        })
    }
}

// 发布
const handlePublish = (row) => {
    ElMessageBox.confirm(`确定发布文章「${row.title}」吗？`, '确认', {
        confirmButtonText: '确认发布',
        cancelButtonText: '取消',
        type: 'info'
    }).then(() => {
        changeArticleStatus(row.id, { status: 1 }).then(() => {
            ElMessage.success('发布成功')
            handleSearch()
        })
    }).catch(() => { })
}

// 下线
const handleUnpublish = (row) => {
    ElMessageBox.confirm(`确定下线文章「${row.title}」吗？下线后前台将不可见。`, '确认', {
        confirmButtonText: '确认下线',
        cancelButtonText: '取消',
        type: 'warning'
    }).then(() => {
        changeArticleStatus(row.id, { status: 2 }).then(() => {
            ElMessage.success('下线成功')
            handleSearch()
        })
    }).catch(() => { })
}

// 删除
const handleDelete = (row) => {
    ElMessageBox.confirm(`确定删除文章「${row.title}」吗？此操作不可恢复。`, '确认', {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'danger'
    }).then(() => {
        deleteArticle(row.id).then(() => {
            ElMessage.success('删除成功')
            handleSearch()
        })
    }).catch(() => { })
}

//分类映射
const categoryMap = reactive({})
//分类列表
const categories = ref([])
onMounted(async () => {
    const data = await categoryTree()
    categories.value = (data || []).map(item => {
        categoryMap[item.id] = item.categoryName
        return { label: item.categoryName, value: item.id }
    })
    formItem.value[1].options = categories.value

    handleSearch({})
})
</script>

<style lang="scss" scoped>
.admin-knowledge {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.table-card {
    background: #fff;
    border: 1px solid #e8efe9;
    border-radius: 14px;
    padding: 6px 6px 0;
    overflow: hidden;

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

.title-cell {
    display: flex;
    align-items: center;
    gap: 10px;

    .doc-ico {
        flex: none;
        width: 32px;
        height: 32px;
        border-radius: 9px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        color: #5b9a72;
        background: rgba(91, 154, 114, 0.1);
    }

    .title-text {
        min-width: 0;
        display: flex;
        flex-direction: column;

        .t {
            font-size: 13.5px;
            color: #26293a;
            font-weight: 550;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
        }

        .s {
            font-size: 11.5px;
            color: #a8adbb;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
            max-width: 320px;
        }
    }
}

.chip {
    display: inline-block;
    padding: 2px 9px;
    font-size: 12px;
    border-radius: 999px;
    color: #5b9a72;
    background: rgba(91, 154, 114, 0.09);
}

.status {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    font-size: 12px;

    &::before {
        content: '';
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
    }

    &.live {
        color: #2fae8e;
    }

    &.draft {
        color: #b0b5c3;
    }

    &.offline {
        color: #e0913f;
    }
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
</style>
