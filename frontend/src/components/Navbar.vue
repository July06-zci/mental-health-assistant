<template>
    <div class="navbar">
        <div class="nav-left">
            <button class="icon-btn" @click="handleCollapse" :title="adminStore.isCollapse ? '展开菜单' : '收起菜单'">
                <el-icon>
                    <component :is="adminStore.isCollapse ? 'Expand' : 'Fold'" />
                </el-icon>
            </button>
            <div class="title-wrap">
                <p class="page-title">{{ route.meta.title || '管理后台' }}</p>
                <p class="page-sub">{{ subTitle }}</p>
            </div>
        </div>

        <div class="nav-right">
            <el-dropdown @command="handleCommand" trigger="click">
                <div class="user-chip">
                    <span class="avatar"><img :src="auth.avatarUrl" :alt="auth.displayName" /></span>
                    <span class="user-name">{{ auth.displayName }}</span>
                    <el-icon class="caret"><ArrowDown /></el-icon>
                </div>
                <template #dropdown>
                    <el-dropdown-menu>
                        <el-dropdown-item command="logout">退出登录</el-dropdown-item>
                    </el-dropdown-menu>
                </template>
            </el-dropdown>
        </div>
    </div>
</template>

<script setup>
import { computed } from 'vue'
import { useAdminStore } from '@/stores/admin'
import { useAuthStore } from '@/stores/auth'
import { logout } from '@/api/admin'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const route = useRoute()

const adminStore = useAdminStore()
const auth = useAuthStore()

const subTitle = computed(() => {
    const map = {
        '/back/dashboard': '内容与情绪数据总览',
        '/back/knowledge': '维护知识库文章与分类',
        '/back/consultations': '查看用户与 AI 的对话记录',
        '/back/emotional': '用户每日情绪打卡记录'
    }
    return map[route.path] || '心理健康 AI 助手 · 管理后台'
})

const handleCollapse = () => adminStore.toggleCollapse()

const handleCommand = async (command) => {
    if (command !== 'logout') return
    try {
        await ElMessageBox.confirm('确定退出登录吗？', '提示', {
            confirmButtonText: '退出',
            cancelButtonText: '取消',
            type: 'warning'
        })
    } catch {
        return
    }
    try {
        await logout()
    } catch {
        // 后端登出失败不阻塞本地清理
    }
    auth.clear()
    // 退出后回到首页（前台），而不是登录页
    router.push('/')
}
</script>

<style lang="scss" scoped>
.navbar {
    height: 68px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 20px;
    background: rgba(255, 255, 255, 0.88);
    backdrop-filter: saturate(180%) blur(12px);
    border-bottom: 1px solid var(--line-weak, #edeef4);
}

.nav-left {
    display: flex;
    align-items: center;
    gap: 14px;
    min-width: 0;
}

.icon-btn {
    width: 34px;
    height: 34px;
    border: 1px solid #e3ece5;
    border-radius: 10px;
    background: #fff;
    color: #5b6070;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: all 0.15s ease;

    &:hover {
        color: #5b9a72;
        border-color: #d6dafa;
        background: #f3f8f4;
    }
}

.title-wrap {
    min-width: 0;

    .page-title {
        margin: 0;
        font-size: 17px;
        font-weight: 650;
        color: #1f2437;
        line-height: 1.25;
    }

    .page-sub {
        margin: 2px 0 0;
        font-size: 12px;
        color: #9aa0b0;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
    }
}

.nav-right {
    display: flex;
    align-items: center;
}

.user-chip {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 5px 10px 5px 5px;
    border-radius: 999px;
    cursor: pointer;
    transition: background 0.15s ease;

    &:hover {
        background: #f5f6fb;
    }

    .avatar {
        width: 30px;
        height: 30px;
        border-radius: 50%;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        font-size: 13px;
        font-weight: 600;
        color: #fff;
        background: linear-gradient(135deg, #5b9a72, #8fbf9f);
        overflow: hidden;
        flex-shrink: 0;
    }

    .avatar img {
        width: 100%;
        height: 100%;
        object-fit: cover;
        display: block;
    }

    .user-name {
        margin: 0;
        font-size: 13px;
        color: #3d4457;
        max-width: 120px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
    }

    .caret {
        color: #b0b5c3;
        font-size: 12px;
    }
}
</style>
