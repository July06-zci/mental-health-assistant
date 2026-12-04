import service from '@/utils/request'

// ---------------- 认证 ----------------
export function login(data) {
    return service.post('/user/login', data)
}

// 注册（对应后端 /api/user/add）
export function register(data) {
    return service.post('/user/add', data)
}

export function logout() {
    return service.post('/user/logout')
}

// ---------------- 知识库 ----------------
export function categoryTree() {
    return service.get('/knowledge/category/tree')
}

export function articlePage(params) {
    return service.get('/knowledge/article/page', { params })
}

export function getArticleDetail(id) {
    return service.get(`/knowledge/article/${id}`)
}

export function createArticle(data) {
    return service.post('/knowledge/article', data)
}

export function updateArticle(id, data) {
    return service.put(`/knowledge/article/${id}`, data)
}

export function changeArticleStatus(id, data) {
    return service.put(`/knowledge/article/${id}/status`, data)
}

export function deleteArticle(id) {
    return service.delete(`/knowledge/article/${id}`)
}

export function uploadFile(file, businessInfo = {}) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('businessType', businessInfo.businessType || 'ARTICLE')
    formData.append('businessId', businessInfo.businessId || '')
    formData.append('businessField', businessInfo.businessField || 'cover')

    return service.post('/file/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    })
}

// ---------------- 后台统计 ----------------
export function getConsultationsPage(params) {
    return service.get('/psychological-chat/sessions', { params })
}

export function getSessionDetail(sessionId) {
    return service.get(`/psychological-chat/sessions/${sessionId}/messages`, { params: { admin: true } })
}

export function deleteConsultationSession(sessionId) {
    return service.delete(`/psychological-chat/sessions/${sessionId}`)
}

export function getEmotionalPage(params) {
    return service.get('/emotion-diary/admin/page', { params })
}

export function deleteEmotional(id) {
    return service.delete(`/emotion-diary/admin/${id}`)
}

export function getAnalyticsOverView() {
    return service.get('/data-analytics/overview')
}
