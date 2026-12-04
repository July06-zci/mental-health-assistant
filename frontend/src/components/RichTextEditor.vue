<template>
    <div class="rich-text-editor-wrapper">
        <div class="rich-text-editor" :class="{ 'is-focused': editorFocused }">
            <!-- 工具栏 -->
            <Toolbar :editor="editorRef" :defaultConfig="toolbarConfig" class="w-e-toolbar-wrapper" />

            <!-- 编辑区 -->
            <div class="w-e-text-container-wrapper">
                <Editor v-model="html" :defaultConfig="editorConfig" :style="{ minHeight: minHeight }"
                    @onChange="handleContentChange" @onCreated="handleEditorCreated" @onFocus="handleFocus"
                    @onBlur="handleBlur" />
            </div>

            <!-- 底部字数提示 -->
            <div class="editor-footer">
                <span class="char-count">
                    {{ textLength }} / {{ maxCharCount }} 字
                </span>
            </div>
        </div>
    </div>
</template>

<script setup>
import { ref, shallowRef, computed, watch, onBeforeUnmount } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import '@wangeditor/editor/dist/css/style.css'

const props = defineProps({
    modelValue: {
        type: String,
        default: ''
    },
    placeholder: {
        type: String,
        default: '请输入文章内容'
    },
    maxCharCount: {
        type: Number,
        default: 5000
    },
    minHeight: {
        type: String,
        default: '340px'
    }
})

const emit = defineEmits(['update:modelValue', 'change', 'created', 'focus', 'blur'])

const editorRef = shallowRef()
const html = ref(props.modelValue)
const editorFocused = ref(false)

// 监听外部 modelValue 变化
watch(
    () => props.modelValue,
    val => {
        html.value = val
    },
    { immediate: true }
)

// 工具栏配置，保持截图样式
const toolbarConfig = {
    toolbarKeys: [
        'bold',
        'italic',
        'underline',
        'color',
        'bgColor',
        'fontSize',
        'fontFamily',
        'header1',
        'header2',
        'header3',
        'bulletedList',
        'numberedList',
        'quote',
        'link',
        'undo',
        'redo'
    ]
}

const editorConfig = {
    placeholder: props.placeholder,
    maxLength: props.maxCharCount,
    showLength: false
}

// 计算纯文本长度
const textLength = computed(() => {
    if (!html.value) return 0
    const text = html.value.replace(/<[^>]+>/g, '').replace(/&nbsp;/g, '')
    return text.length
})

const handleContentChange = editor => {
    const contentHtml = editor.getHtml()
    html.value = contentHtml
    emit('update:modelValue', contentHtml)
    emit('change', contentHtml)
}

const handleEditorCreated = editor => {
    editorRef.value = editor
    emit('created', editor)
}

const handleFocus = () => {
    editorFocused.value = true
    emit('focus')
}

const handleBlur = () => {
    editorFocused.value = false
    emit('blur')
}

onBeforeUnmount(() => {
    if (editorRef.value) {
        editorRef.value.destroy()
    }
})
</script>

<style lang="scss" scoped>
.rich-text-editor-wrapper {
    width: 100%;
}

.rich-text-editor {
    border: 1px solid #e5e7eb;
    border-radius: 4px;
    overflow: hidden;
    display: flex;
    flex-direction: column;
    background-color: #fff;
}

.rich-text-editor.is-focused {
    border-color: #409eff;
    box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.15);
}

/* 工具栏 */
.w-e-toolbar-wrapper {
    border-bottom: 1px solid #e5e7eb;
    background-color: #fafafa;
    flex-shrink: 0;
}

/* 编辑区域，限制高度并允许滚动 */
.w-e-text-container-wrapper {
    flex: 1;
    overflow-y: auto;
    background-color: #fff;
}

/* 底部字数提示，固定在编辑器底部，不会被盖住 */
.editor-footer {
    padding: 6px 12px;
    background-color: #fafafa;
    border-top: 1px solid #e5e7eb;
    text-align: right;
    flex-shrink: 0;
}

.char-count {
    font-size: 12px;
    color: #909399;
}
</style>
