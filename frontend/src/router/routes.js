import BackendLayout from '@/components/BackendLayout.vue'
import AuthLayout from '@/components/AuthLayout.vue'
import FrontendLayout from '@/components/FrontendLayout.vue'

/**
 * meta.requiresAuth：需要登录
 * meta.requiresAdmin：需要管理员（userType === 2）
 * meta.title：页面标题（浏览器标签 + 后台顶栏）
 * meta.icon：后台侧栏图标（Element Plus 图标名）
 */
export const frontendRoutes = [
    {
        path: '/',
        component: FrontendLayout,
        children: [
            { path: '', name: 'home', component: () => import('@/views/home.vue'), meta: { title: '首页' } },
            {
                path: 'consultation/:sessionId?',
                name: 'consultation',
                component: () => import('@/views/consultation.vue'),
                meta: { title: 'AI 咨询', requiresAuth: true }
            },
            {
                path: 'emotion-diary',
                name: 'emotionDiary',
                component: () => import('@/views/emotionDiary.vue'),
                meta: { title: '情绪日记', requiresAuth: true }
            },
            {
                path: 'knowledge',
                name: 'knowledge',
                component: () => import('@/views/frontendKnowledge.vue'),
                meta: { title: '知识库' }
            },
            {
                path: 'knowledge/:id',
                name: 'articleDetail',
                component: () => import('@/views/articleDetail.vue'),
                meta: { title: '文章详情' }
            },
            {
                path: 'profile',
                name: 'profile',
                component: () => import('@/views/profile.vue'),
                meta: { title: '个人中心', requiresAuth: true }
            }
        ]
    }
]

export const backendRoutes = [
    {
        path: '/back',
        redirect: '/back/dashboard',
        component: BackendLayout,
        meta: { requiresAuth: true, requiresAdmin: true },
        children: [
            {
                path: 'dashboard',
                name: 'adminDashboard',
                component: () => import('@/views/dashboard.vue'),
                meta: { title: '数据分析', icon: 'TrendCharts' }
            },
            {
                path: 'knowledge',
                name: 'adminKnowledge',
                component: () => import('@/views/knowledge.vue'),
                meta: { title: '知识文章', icon: 'ChatLineSquare' }
            },
            {
                path: 'consultations',
                name: 'adminConsultations',
                component: () => import('@/views/consultations.vue'),
                meta: { title: '咨询记录', icon: 'Message' }
            },
            {
                path: 'emotional',
                name: 'adminEmotional',
                component: () => import('@/views/emotional.vue'),
                meta: { title: '情绪日志', icon: 'Sunny' }
            }
        ]
    },
    {
        path: '/auth',
        component: AuthLayout,
        children: [
            { path: 'login', name: 'login', component: () => import('@/views/login.vue'), meta: { title: '登录' } },
            { path: 'register', name: 'register', component: () => import('@/views/register.vue'), meta: { title: '注册' } }
        ]
    }
]
