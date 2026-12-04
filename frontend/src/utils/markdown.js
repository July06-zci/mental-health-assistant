/**
 * 轻量 Markdown 渲染（AI 回复用）
 * 只处理对话里真正会出现的语法：标题、加粗、斜体、行内代码、代码块、
 * 有序/无序列表、引用、分割线、链接。不引入第三方依赖，避免打包体积。
 *
 * 安全：先整体 HTML 转义，再做白名单式替换，天然免疫 XSS。
 */

function escapeHtml(str) {
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;')
}

function inline(text) {
    return text
        // 行内代码
        .replace(/`([^`\n]+)`/g, '<code class="md-code">$1</code>')
        // 加粗
        .replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>')
        .replace(/__([^_\n]+)__/g, '<strong>$1</strong>')
        // 斜体
        .replace(/(^|[^*])\*([^*\n]+)\*/g, '$1<em>$2</em>')
        // 链接（只允许 http/https）
        .replace(/\[([^\]\n]+)\]\((https?:\/\/[^\s)]+)\)/g,
            '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>')
}

/**
 * @param {string} markdown
 * @returns {string} 安全的 HTML
 */
export function renderMarkdown(markdown) {
    if (!markdown) return ''

    const escaped = escapeHtml(markdown).replace(/\r\n/g, '\n')
    // 先把代码块挖出来，避免内部内容被后续规则破坏
    const codeBlocks = []
    let text = escaped.replace(/```(\w*)\n?([\s\S]*?)```/g, (_, lang, code) => {
        codeBlocks.push(
            `<pre class="md-pre"><code>${code.replace(/\n$/, '')}</code></pre>`
        )
        return `\u0000CODE${codeBlocks.length - 1}\u0000`
    })

    const lines = text.split('\n')
    const html = []
    let listType = null

    const closeList = () => {
        if (listType) {
            html.push(`</${listType}>`)
            listType = null
        }
    }

    for (const rawLine of lines) {
        const line = rawLine.trimEnd()

        if (!line.trim()) {
            closeList()
            continue
        }

        // 占位符（代码块）
        if (/^\u0000CODE\d+\u0000$/.test(line.trim())) {
            closeList()
            html.push(line.trim().replace(/\u0000CODE(\d+)\u0000/g, (_, i) => codeBlocks[i]))
            continue
        }

        // 分割线
        if (/^(-{3,}|\*{3,}|_{3,})$/.test(line.trim())) {
            closeList()
            html.push('<hr class="md-hr" />')
            continue
        }

        // 标题
        const heading = line.match(/^(#{1,4})\s+(.*)$/)
        if (heading) {
            closeList()
            const level = Math.min(heading[1].length + 2, 6)
            html.push(`<h${level} class="md-h">${inline(heading[2])}</h${level}>`)
            continue
        }

        // 引用
        if (/^&gt;\s?/.test(line.trim())) {
            closeList()
            html.push(`<blockquote class="md-quote">${inline(line.trim().replace(/^&gt;\s?/, ''))}</blockquote>`)
            continue
        }

        // 无序列表
        const ul = line.match(/^\s*[-*+]\s+(.*)$/)
        if (ul) {
            if (listType !== 'ul') {
                closeList()
                html.push('<ul class="md-ul">')
                listType = 'ul'
            }
            html.push(`<li>${inline(ul[1])}</li>`)
            continue
        }

        // 有序列表
        const ol = line.match(/^\s*\d+[.)]\s+(.*)$/)
        if (ol) {
            if (listType !== 'ol') {
                closeList()
                html.push('<ol class="md-ol">')
                listType = 'ol'
            }
            html.push(`<li>${inline(ol[1])}</li>`)
            continue
        }

        closeList()
        html.push(`<p class="md-p">${inline(line)}</p>`)
    }

    closeList()
    return html.join('')
}

/** 纯文本化（用于复制、标题截取等场景） */
export function stripMarkdown(text) {
    return String(text || '')
        .replace(/```[\s\S]*?```/g, '')
        .replace(/[*_`#>~-]/g, '')
        .replace(/\[([^\]]+)\]\([^)]*\)/g, '$1')
        .replace(/\s+/g, ' ')
        .trim()
}

/** 把日期时间格式化成"刚刚 / 3 分钟前 / 昨天 21:30" */
export function formatTime(value) {
    if (!value) return ''
    const date = typeof value === 'string' ? new Date(value.replace(' ', 'T')) : new Date(value)
    if (Number.isNaN(date.getTime())) return String(value)

    const now = new Date()
    const diff = now - date
    const dayMs = 86400000

    if (diff < 60000) return '刚刚'
    if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前`

    const hh = String(date.getHours()).padStart(2, '0')
    const mm = String(date.getMinutes()).padStart(2, '0')

    const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate())
    if (date >= startOfToday) return `今天 ${hh}:${mm}`
    if (date >= new Date(startOfToday - dayMs)) return `昨天 ${hh}:${mm}`

    const sameYear = date.getFullYear() === now.getFullYear()
    const md = `${date.getMonth() + 1}月${date.getDate()}日`
    return sameYear ? `${md} ${hh}:${mm}` : `${date.getFullYear()}年${md}`
}
