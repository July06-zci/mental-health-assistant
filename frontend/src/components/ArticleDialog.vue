<template>
    <el-dialog :title="isEdit ? '编辑文章' : '新增文章'" v-model="dialogVisible" width="860px" top="6vh" @close="handleClose">
        <el-form :model="formData" :rules="rules" ref="formRef" label-position="top" class="article-form">
            <el-form-item label="文章标题" prop="title">
                <el-input v-model="formData.title" placeholder="请输入文章标题" maxlength="200" show-word-limit clearable />
            </el-form-item>

            <div class="form-row">
                <el-form-item label="所属分类" prop="categoryId">
                    <el-select v-model="formData.categoryId" placeholder="请选择分类" style="width: 100%">
                        <el-option v-for="item in props.categories" :key="item.value" :label="item.label"
                            :value="item.value" />
                    </el-select>
                </el-form-item>
                <el-form-item label="标签" prop="tags">
                    <el-select v-model="formData.tagArray" placeholder="输入后回车添加" multiple filterable allow-create
                        style="width: 100%">
                        <el-option v-for="tag in commonTags" :key="tag" :label="tag" :value="tag" />
                    </el-select>
                </el-form-item>
            </div>

            <el-form-item label="文章摘要" prop="summary">
                <el-input v-model="formData.summary" type="textarea" placeholder="一句话说明这篇文章讲什么（可选）" maxlength="1000"
                    show-word-limit :rows="3" />
            </el-form-item>

            <el-form-item label="封面图片">
                <div class="cover-upload">
                    <el-upload class="cover-box" action="#" :before-upload="beforeUpload"
                        :http-request="handleUploadRequest" :show-file-list="false" accept="image/*">
                        <div v-if="!imgUrl" class="cover-placeholder">
                            <el-icon><Plus /></el-icon>
                            <span>点击上传封面</span>
                            <em>建议 16:9，小于 5MB</em>
                        </div>
                        <img v-else :src="imgUrl" class="cover-image" alt="封面图片" />
                    </el-upload>
                    <el-button v-if="imgUrl" type="danger" link @click="handleRemove">移除封面</el-button>
                </div>
            </el-form-item>

            <el-form-item label="文章内容" prop="content">
                <RichTextEditor v-model="formData.content" placeholder="在这里撰写正文，支持标题、加粗、列表、引用等富文本格式。"
                    :maxCharCount="5000" @change="handleContentChange" @created="handleEditorCreated"
                    min-height="360px" />
            </el-form-item>
        </el-form>

        <div v-if="btnPreview" class="preview">
            <h3>内容预览</h3>
            <div class="preview-body rich" v-html="formData.content"></div>
        </div>

        <template #footer>
            <el-button @click="btnPreview = !btnPreview">{{ btnPreview ? '隐藏预览' : '预览效果' }}</el-button>
            <el-button @click="handleClose">取消</el-button>
            <el-button type="primary" @click="handleSubmit" :loading="loading">
                {{ isEdit ? '更新文章' : '创建文章' }}
            </el-button>
        </template>
    </el-dialog>
</template>

<script setup>

import { ElMessage } from 'element-plus'
import { ref, computed, reactive, nextTick, watch } from 'vue'
import { uploadFile, createArticle, updateArticle } from '@/api/admin'
import { resolveFile } from '@/config/index.js'
import RichTextEditor from '@/components/RichTextEditor.vue'

const props = defineProps({
    modelValue: {
        type: Boolean,
        default: false
    },
    categories: {
        type: Array,
        default: () => []
    },
    article: {
        type: Object,
        default: null
    }
})

const emit = defineEmits(['update:modelValue', 'success'])

const dialogVisible = computed({
    get() {
        return props.modelValue
    },
    set(val) {
        emit('update:modelValue', val)
    }
})

const isEdit = computed(() => !!props.article?.id)

// 监听编辑数据
watch(() => props.article, (newVal) => {
    if (newVal) {
        nextTick(() => {
            Object.assign(formData, newVal)
            formData.categoryId = newVal.category ?? newVal.categoryId ?? ''
            formData.tagArray = newVal.tags ? String(newVal.tags).split(',').filter(Boolean) : []
            // 使用现有Id
            businessId.value = newVal.id
            //封面Url
            imgUrl.value = resolveFile(newVal.coverImage)
            // 编辑器内容回填
            if (newVal.content && editorInstance.value) {
                editorInstance.value.setHtml(newVal.content)
            }
        })
    }
})

const handleClose = () => {
    // 重置表单
    formRef.value?.resetFields()
    // 重置ID
    businessId.value = null
    // 重置标签
    formData.tagArray = []
    // 重置封面和数据
    handleRemove()
    btnPreview.value = false
    emit('update:modelValue', false)
}

// 表单数据
const formData = reactive({
    "title": "",
    "content": "",
    "coverImage": "",
    "categoryId": "",
    "summary": "",
    "tags": "",
    "id": "",
    "tagArray": []
})

const rules = reactive({
    title: [
        { required: true, message: '请输入文章标题', trigger: 'blur' },
        { max: 200, message: '文章标题最多200个字符', trigger: 'blur' }
    ],
    categoryId: [
        { required: true, message: '请选择分类', trigger: 'change' }
    ],
    content: [
        { required: true, message: '请输入文章内容', trigger: 'blur' },
        { max: 5000, message: '文章内容最多5000个字符', trigger: 'blur' }
    ]
})

const commonTags = [
    '情绪管理', '焦虑', '抑郁', '压力', '睡眠',
    '冥想', '正念', '放松', '心理健康', '自我成长',
    '人际关系', '工作压力', '学习方法', '生活技巧'
]

// 上传
const imgUrl = ref('')
const beforeUpload = (file) => {
    const isImage = file.type.startsWith('image/')
    const isLt5M = file.size / 1024 / 1024 < 5
    if (!isImage) {
        ElMessage.error('上传封面图片，请选择图片文件')
        return false
    }

    if (!isLt5M) {
        ElMessage.error('上传封面图片，图片大小不能超过5MB')
        return false
    }
    return true
}

const businessId = ref('')
const handleUploadRequest = async ({ file }) => {
    //UUID生成
    businessId.value = crypto.randomUUID()
    const fileRes = await uploadFile(file, {
        businessId: businessId.value
    })

    // 拼接完整的图片地址
    imgUrl.value = resolveFile(fileRes.filePath)
    formData.coverImage = fileRes.filePath
}

const handleRemove = () => {
    imgUrl.value = ''
    formData.coverImage = ''
}

//富文本
const handleContentChange = (data) => {
    formData.content = data.html
}

const editorInstance = ref(null)
const handleEditorCreated = (editor) => {
    editorInstance.value = editor

    // 编辑
    if (formData.content && editor) {
        nextTick(() => {
            editor.setHtml(formData.content)
        })
    }
}
const btnPreview = ref(false)

// 提交
const formRef = ref()
const loading = ref(false)
const handleSubmit = async () => {
    if (!formRef.value) return
    try {
        await formRef.value.validate()
    } catch {
        return
    }

    loading.value = true
    const submitData = {
        ...formData,
        category: formData.categoryId,
        tags: (formData.tagArray || []).join(',')
    }
    delete submitData.tagArray

    try {
        if (!isEdit.value) {
            submitData.id = null
            await createArticle(submitData)
        } else {
            await updateArticle(props.article.id, submitData)
        }
        ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
        emit('success')
    } finally {
        loading.value = false
    }
}
</script>

<style lang="scss" scoped>
.article-form {
    :deep(.el-form-item__label) {
        font-size: 12.5px;
        color: #6b7080;
        padding-bottom: 4px;
    }
}

.form-row {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 16px;
}

.cover-upload {
    display: flex;
    align-items: flex-end;
    gap: 12px;

    :deep(.el-upload) {
        border-radius: 12px;
        overflow: hidden;
    }
}

.cover-placeholder {
    width: 220px;
    height: 124px;
    border: 1.5px dashed #dcdfec;
    border-radius: 12px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    color: #9aa0b0;
    background: #f6faf7;
    transition: all 0.15s ease;

    &:hover {
        border-color: #bcd8c5;
        color: #5b9a72;
        background: #f6f7ff;
    }

    .el-icon {
        font-size: 20px;
    }

    span {
        font-size: 12.5px;
    }

    em {
        font-style: normal;
        font-size: 11px;
        color: #c0c4d1;
    }
}

.cover-image {
    width: 220px;
    height: 124px;
    display: block;
    object-fit: cover;
    border-radius: 12px;
    border: 1px solid #e8efe9;
}

.preview {
    margin-top: 8px;
    border: 1px solid #e8efe9;
    border-radius: 12px;
    padding: 14px 16px;
    background: #f6faf7;

    h3 {
        margin: 0 0 8px;
        font-size: 13px;
        color: #6b7080;
        font-weight: 600;
    }

    .preview-body {
        font-size: 13.5px;
        line-height: 1.8;
        color: #3d4457;
        max-height: 300px;
        overflow-y: auto;
    }
}
</style>
