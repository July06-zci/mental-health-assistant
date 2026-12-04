import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getCurrentUser } from '@/api/user'
import { resolveFile } from '@/config'
import defaultUserAvatar from '@/assets/img/user-picture.jpg'
import adminAvatar from '@/assets/img/logo-xinyu-core.jpg'

/**
 * 登录态管理
 * token / userInfo 持久化在 localStorage，页面刷新后自动恢复
 */
export const useAuthStore = defineStore('auth', () => {
    const token = ref(localStorage.getItem('token') || '')
    const userInfo = ref(safeParse(localStorage.getItem('userInfo')))

    const isLoggedIn = computed(() => !!token.value)
    const isAdmin = computed(() => Number(userInfo.value?.userType) === 2)
    const displayName = computed(
        () => userInfo.value?.displayName || userInfo.value?.nickname || userInfo.value?.username || '访客'
    )
    const avatarText = computed(() => (displayName.value || 'U').slice(0, 1).toUpperCase())

    /**
     * 头像地址（全站统一）：
     * 1. 用户在个人中心上传过自定义头像 → 用上传的
     * 2. 管理员 → 品牌图 logo-xinyu-core
     * 3. 普通用户 → 默认头像 user-picture
     */
    const avatarUrl = computed(() => {
        const custom = userInfo.value?.avatar
        if (custom) return resolveFile(custom)
        return isAdmin.value ? adminAvatar : defaultUserAvatar
    })

    function safeParse(str) {
        if (!str) return null
        try {
            return JSON.parse(str)
        } catch {
            return null
        }
    }

    function setAuth(data) {
        token.value = data?.token || ''
        userInfo.value = data?.userInfo || null
        if (token.value) localStorage.setItem('token', token.value)
        if (userInfo.value) localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
        if (data?.roleType) localStorage.setItem('roleType', String(data.roleType))
    }

    function setUser(info) {
        userInfo.value = info
        localStorage.setItem('userInfo', JSON.stringify(info || {}))
    }

    function clear() {
        token.value = ''
        userInfo.value = null
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
    }

    /** 拉取最新的用户信息（刷新页面后同步昵称/头像等） */
    async function refresh() {
        if (!token.value) return null
        try {
            const info = await getCurrentUser()
            setUser(info)
            return info
        } catch {
            return null
        }
    }

    return {
        token,
        userInfo,
        isLoggedIn,
        isAdmin,
        displayName,
        avatarText,
        avatarUrl,
        setAuth,
        setUser,
        clear,
        refresh
    }
})
