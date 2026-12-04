import { createRouter, createWebHistory } from 'vue-router'
import { backendRoutes, frontendRoutes } from './routes'

const routes = [...frontendRoutes, ...backendRoutes]

routes.push({ path: '/:pathMatch(.*)*', redirect: '/' })

const router = createRouter({
    history: createWebHistory(),
    routes,
    scrollBehavior: () => ({ top: 0 })
})

function readUser() {
    try {
        return JSON.parse(localStorage.getItem('userInfo') || 'null')
    } catch {
        return null
    }
}

/** 管理员判定：兼容 userInfo.userType 与登录响应里的 roleType 两种字段 */
function isAdminUser() {
    const user = readUser()
    return Number(user?.userType) === 2 || localStorage.getItem('roleType') === '2'
}

// 路由守卫
router.beforeEach((to) => {
    const token = localStorage.getItem('token')
    const target = to.matched.find((r) => r.meta?.requiresAuth || r.meta?.requiresAdmin)
    const needAuth = !!target?.meta?.requiresAuth || !!target?.meta?.requiresAdmin
    const needAdmin = !!target?.meta?.requiresAdmin

    // 已登录用户访问登录/注册页 -> 回首页
    if (token && to.path.startsWith('/auth')) {
        return isAdminUser() ? '/back/dashboard' : '/'
    }

    if (token && isAdminUser()) {
        // 管理员不做前台操作：首页/个人中心一律回后台，避免登录后落到前台
        if (to.path === '/' || to.path === '/profile') return '/back/dashboard'
    }

    if (!needAuth) return true

    if (!token) {
        return { path: '/auth/login', query: { redirect: to.fullPath } }
    }

    if (needAdmin) {
        if (!isAdminUser()) {
            return { path: '/', query: { forbidden: '1' } }
        }
    }

    return true
})

router.afterEach((to) => {
    const base = '心屿'
    document.title = to.meta?.title ? `${to.meta.title} · ${base}` : base
})

export default router
export { frontendRoutes, backendRoutes }
