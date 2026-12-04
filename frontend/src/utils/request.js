import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 统一请求层
 * 约定：后端返回 { code, msg, data }
 *  - 成功：直接 resolve(data)，业务代码拿到的就是真正的数据
 *  - 失败：ElMessage 提示 + reject(Error)，业务代码只需关心成功分支
 *  - 登录态失效（HTTP 401 / code A0301 / A0230）：清理本地登录信息并跳登录
 */

const AUTH_CODES = new Set(['401', 'A0301', 'A0230'])

let redirecting = false

function toLogin() {
    if (redirecting) return
    redirecting = true
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')

    const current = window.location.pathname + window.location.search
    const target = current.startsWith('/auth') ? '/auth/login' : `/auth/login?redirect=${encodeURIComponent(current)}`
    window.location.href = target
}

const service = axios.create({
    baseURL: '/api',
    // AI 首句生成是同步调用大模型，5s 太短
    timeout: 60000
})

// ---------------- 请求拦截 ----------------
service.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('token')
        if (token) {
            config.headers['token'] = token
        }
        return config
    },
    (error) => Promise.reject(error)
)

// ---------------- 响应拦截 ----------------
service.interceptors.response.use(
    (response) => {
        const body = response.data

        // 非标准响应（比如文件流），原样返回
        if (!body || typeof body !== 'object' || body.code === undefined) {
            return body
        }

        if (String(body.code) === '200') {
            return body.data
        }

        // 登录态问题：跳登录页
        if (AUTH_CODES.has(String(body.code))) {
            if (!response.config.url?.includes('/user/login')) {
                ElMessage.warning(body.msg || '登录已过期，请重新登录')
                toLogin()
            }
            return Promise.reject(new Error(body.msg || '登录已过期'))
        }

        // 其他业务错误：统一提示，并把错误抛给调用方
        const msg = body.msg || body.data || '请求失败'
        ElMessage.error(typeof msg === 'string' ? msg : '请求失败')
        return Promise.reject(new Error(typeof msg === 'string' ? msg : '请求失败'))
    },
    (error) => {
        const status = error?.response?.status
        const body = error?.response?.data
        const url = error?.config?.url || ''

        if (status === 401) {
            ElMessage.warning(body?.msg || '登录已过期，请重新登录')
            if (!url.includes('/user/login')) toLogin()
            return Promise.reject(error)
        }

        if (status === 400 && body?.msg) {
            ElMessage.error(body.msg)
            return Promise.reject(error)
        }

        let msg = '网络异常，请稍后再试'
        if (error.code === 'ECONNABORTED') {
            msg = '请求超时，请稍后再试'
        } else if (status === 403) {
            msg = body?.msg || '没有权限执行该操作'
        } else if (status >= 500) {
            msg = body?.msg || '服务器开小差了，请稍后再试'
        } else if (body?.msg) {
            msg = body.msg
        }

        ElMessage.error(msg)
        return Promise.reject(error)
    }
)

/** 兼容旧调用：有些地方仍然依赖 { code, msg, data } 原始结构 */
export function rawRequest(config) {
    return axios({
        baseURL: '/api',
        timeout: 60000,
        ...config,
        headers: {
            token: localStorage.getItem('token') || '',
            ...(config.headers || {})
        }
    }).then((res) => res.data)
}

export default service
