import service from '@/utils/request'
import { STREAM_URL } from '@/config'

/**
 * 用户端 API
 * 注意：request.js 的响应拦截器已经把 Result 解包，这里拿到的就是 data 本体
 */

// ---------------- 用户 ----------------
export function getCurrentUser() {
    return service.get('/user/current')
}

export function updateProfile(data) {
    return service.put('/user/profile', data)
}

export function updatePassword(data) {
    return service.put('/user/password', data)
}

// ---------------- AI 咨询 ----------------

/** 开启一次会话（后端会同步生成 AI 开场白） */
export function startSession(data) {
    return service.post('/psychological-chat/session/start', data)
}

/** 我的历史会话 */
export function mySessions(limit = 50) {
    return service.get('/psychological-chat/my-sessions', { params: { limit } })
}

/** 某个会话的消息 */
export function sessionMessages(sessionId) {
    return service.get(`/psychological-chat/sessions/${sessionId}/messages`)
}

/** 删除会话 */
export function deleteSession(sessionId) {
    return service.delete(`/psychological-chat/sessions/${sessionId}`)
}

/**
 * 流式对话（SSE over POST）
 * 后端事件：message -> {content}，done -> {}，error -> {code,msg}
 *
 * @param {Object}   params    { sessionId, userMessage }
 * @param {Function} handlers  { onMessage, onDone, onError }
 * @returns {{ abort: Function }} 可用于"停止生成"
 */
export function streamChat(params, { onMessage, onDone, onError } = {}) {
    const controller = new AbortController()
    let finished = false

    const finish = (fn, arg) => {
        if (finished) return
        finished = true
        fn?.(arg)
    }

    fetch(STREAM_URL, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            token: localStorage.getItem('token') || ''
        },
        body: JSON.stringify(params),
        signal: controller.signal
    })
        .then(async (res) => {
            if (res.status === 401) {
                throw new Error('登录已过期，请重新登录')
            }
            if (!res.ok || !res.body) {
                throw new Error('HTTP ' + res.status)
            }

            const reader = res.body.getReader()
            const decoder = new TextDecoder('utf-8')
            let buffer = ''

            const dispatch = (block) => {
                let event = 'message'
                const dataLines = []
                for (const line of block.split('\n')) {
                    if (line.startsWith('event:')) event = line.slice(6).trim()
                    else if (line.startsWith('data:')) dataLines.push(line.slice(5).trim())
                }
                const raw = dataLines.join('\n')
                if (!raw) return

                let payload = null
                try {
                    payload = JSON.parse(raw)
                } catch {
                    // 某些实现会直接推纯文本
                    if (event === 'message' && raw) finish(onMessage, raw)
                    return
                }

                if (event === 'message') {
                    const content = payload?.content ?? payload?.data?.content
                    if (content) onMessage?.(content)
                } else if (event === 'error') {
                    finish(onError, new Error(payload?.msg || 'AI 服务出错了'))
                } else if (event === 'done') {
                    finish(onDone)
                }
            }

            while (!finished) {
                const { done, value } = await reader.read()
                if (done) break
                buffer += decoder.decode(value, { stream: true })

                let sep
                while ((sep = buffer.indexOf('\n\n')) !== -1) {
                    const block = buffer.slice(0, sep)
                    buffer = buffer.slice(sep + 2)
                    if (block.trim()) dispatch(block)
                }
            }

            if (buffer.trim()) dispatch(buffer)
            finish(onDone)
        })
        .catch((err) => {
            if (err?.name === 'AbortError') {
                // 用户主动停止，按正常结束处理
                finish(onDone)
                return
            }
            finish(onError, err)
        })

    return {
        abort() {
            if (finished) return
            finished = true
            controller.abort()
            onDone?.()
        }
    }
}

// ---------------- 情绪日记 ----------------
export function createEmotionDiary(data, overwrite = false) {
    return service.post('/emotion-diary', data, { params: { overwrite } })
}

export function myEmotionDiaries() {
    return service.get('/emotion-diary/my')
}

export function emotionOverview(days = 14) {
    return service.get('/emotion-diary/overview', { params: { days } })
}

export function deleteMyDiary(id) {
    return service.delete(`/emotion-diary/${id}`)
}

export function reAnalyzeDiary(id) {
    return service.post(`/emotion-diary/${id}/analyze`)
}
