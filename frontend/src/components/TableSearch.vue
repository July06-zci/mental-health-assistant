<template>
    <div class="table-search">
        <el-form ref="ruleFormRef" :model="formData" class="search-form" @submit.prevent>
            <el-row :gutter="16">
                <template v-for="item in formItemAttrs" :key="item.prop">
                    <el-col v-bind="item.col">
                        <el-form-item :label="item.label" :prop="item.prop">
                            <component v-model="formData[item.prop]" :is="isComp(item.comp)"
                                :placeholder="item.placeholder" clearable>
                                <template v-if="item.comp === 'select'">
                                    <el-option label="全部" value="" />
                                    <el-option v-for="option in item.options" :key="option.value" :label="option.label"
                                        :value="option.value" />
                                </template>
                            </component>
                        </el-form-item>
                    </el-col>
                </template>
                <el-col :xs="24" :sm="12" :md="8" :lg="6" :xl="6" class="btn-col">
                    <el-button type="primary" @click="handleSearch">
                        <el-icon style="margin-right: 4px"><Search /></el-icon>查询
                    </el-button>
                    <el-button @click="handleReset(ruleFormRef)">重置</el-button>
                </el-col>
            </el-row>
        </el-form>
    </div>
</template>

<script setup>

import { ref, reactive, computed } from 'vue'

// 表单数据
const formData = reactive({})

const props = defineProps({
    formItem: {
        type: Array,
        default: () => []
    }
})

const emit = defineEmits(['search'])

const formItemAttrs = computed(() => {
    const { formItem } = props
    formItem.forEach(item => {
        item.col = { xs: 24, sm: 12, md: 8, lg: 6, xl: 6 }
    })
    return formItem
})

const ruleFormRef = ref()

const isComp = (comp) => {
    return {
        input: 'el-input',
        select: 'el-select'
    }
    [comp]
}

const handleSearch = () => {
    emit('search', formData)
}
const handleReset = (formEl) => {
    if (!formEl) return
    formEl.resetFields()
    emit('search', formData)
}
</script>

<style lang="scss" scoped>
.table-search {
    background: #fff;
    border: 1px solid #e8efe9;
    border-radius: 14px;
    padding: 16px 18px 4px;

    :deep(.el-form-item) {
        margin-bottom: 14px;
    }

    :deep(.el-form-item__label) {
        font-size: 13px;
        color: #6b7080;
    }

    .btn-col {
        display: flex;
        align-items: flex-start;
        gap: 8px;
        margin-bottom: 14px;
    }
}
</style>
