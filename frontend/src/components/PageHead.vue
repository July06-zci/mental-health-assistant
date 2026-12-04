<template>
    <div class="page-head">
        <div class="head-main">
            <h2 class="page-title">{{ props.title }}</h2>
            <p class="page-desc" v-if="props.desc">{{ props.desc }}</p>
        </div>
        <div class="action-btn">
            <slot name="buttons"></slot>
        </div>
    </div>
</template>

<script setup>
const props = defineProps({
    title: {
        type: String,
        default: '页面标题'
    },
    desc: {
        type: String,
        default: ''
    }
})
</script>

<style lang="scss" scoped>
.page-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    flex-wrap: wrap;
    margin-bottom: 16px;

    .head-main {
        min-width: 0;
    }

    .page-title {
        margin: 0;
        font-size: 20px;
        font-weight: 650;
        color: #1f2437;
        letter-spacing: -0.2px;
    }

    .page-desc {
        margin: 4px 0 0;
        font-size: 12.5px;
        color: #9aa0b0;
    }

    .action-btn {
        display: flex;
        align-items: center;
        gap: 10px;
    }
}
</style>
