<template>
    <el-aside :width="isCollapse ? '72px' : '248px'" class="sidebar">
        <el-menu :collapse="isCollapse" :default-active="activeMenu" class="menu-style" :collapse-transition="false">

            <div class="brand">
                <span class="brand-logo">
                    <img :src="brandLogo" alt="心屿" />
                </span>
                <div class="info-card" v-if="!isCollapse">
                    <h1 class="brand-title">心屿</h1>
                    <p class="brand-subtitle">管理后台</p>
                </div>
            </div>

            <div class="menu-caption" v-if="!isCollapse">数据与内容</div>

            <el-menu-item v-for="item in menus" :key="item.path" :index="item.path" @click="selectMenu(item)">
                <el-icon>
                    <component :is="item.meta.icon" />
                </el-icon>
                <template #title>{{ item.meta.title }}</template>
            </el-menu-item>

        </el-menu>
    </el-aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAdminStore } from '@/stores/admin'
import { backendRoutes } from '@/router/routes'

// 品牌图标
const brandLogo = new URL('@/assets/img/logo-xinyu-core.jpg', import.meta.url).href

const adminStore = useAdminStore()
const isCollapse = computed(() => adminStore.isCollapse)

const router = useRouter()
const route = useRoute()

// 显式取后台路由的 children，避免依赖 routes 数组下标
const menus = computed(() => {
    const back = backendRoutes.find((r) => r.path === '/back')
    return (back?.children || [])
        .filter((item) => item.meta?.icon)
        .map((item) => ({ ...item, path: `/back/${item.path}` }))
})

const activeMenu = computed(() => route.path)

const selectMenu = (item) => {
    if (route.path !== item.path) router.push(item.path)
}
</script>

<style lang="scss" scoped>
.sidebar {
    display: flex;
    flex-direction: column;
    background: #ffffff;
    border-right: 1px solid var(--line-weak, #edeef4);
    transition: width 0.2s ease;
}

.menu-style {
    flex: 1;
    height: auto;
    border-right: none;
    padding: 10px 10px 0;

    :deep(.el-menu-item) {
        height: 44px;
        line-height: 44px;
        border-radius: 10px;
        margin-bottom: 4px;
        font-size: 14px;
        color: #5b6070;

        &:hover {
            background: #f5f6fb;
            color: #3d4457;
        }

        &.is-active {
            color: #fff;
            background: linear-gradient(135deg, #5b9a72, #7db38f);
            box-shadow: 0 6px 16px -8px rgba(91, 154, 114, 0.9);
        }
    }
}

.brand {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 8px 14px;

    .brand-logo {
        flex: none;
        width: 36px;
        height: 36px;
        border-radius: 11px;
        overflow: hidden;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        background: #fff;
        box-shadow: 0 8px 18px -10px rgba(91, 154, 114, 1);

        img {
            width: 100%;
            height: 100%;
            object-fit: cover;
            display: block;
        }
    }

    .info-card {
        min-width: 0;

        .brand-title {
            margin: 0;
            font-size: 16px;
            font-weight: 700;
            letter-spacing: 0.5px;
            color: #1f2437;
        }

        .brand-subtitle {
            margin: 2px 0 0;
            font-size: 12px;
            color: #9aa0b0;
        }
    }
}

.menu-caption {
    padding: 6px 12px 8px;
    font-size: 12px;
    color: #b0b5c3;
    letter-spacing: 0.4px;
}

// 折叠态
.menu-style.el-menu--collapse {
    padding: 10px 6px 0;

    .brand {
        padding: 6px 0 14px;
        justify-content: center;
    }
}
</style>
