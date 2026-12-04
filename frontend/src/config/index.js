/**
 * 文件访问根地址。
 * 开发环境：vite 把 /api、/uploads 代理到后端（见 vite.config.js），同源直连即可；
 * 生产环境：前端构建产物由后端托管，同样同源。
 * 如需把静态文件放到独立的文件服务器，把 VITE_FILE_BASE_URL 配成完整地址，如 https://files.example.com/
 */
export const fileBaseUrl = import.meta.env.VITE_FILE_BASE_URL || ''

/** 把后端返回的相对路径（uploads/xxx.jpg）拼成可直接访问的 URL */
export function resolveFile(path) {
    if (!path) return ''
    if (/^(https?:)?\/\//.test(path) || path.startsWith('data:')) return path
    return fileBaseUrl.replace(/\/$/, '') + '/' + path.replace(/^\//, '')
}

/** 大模型流式对话地址（相对路径，走 vite 代理） */
export const STREAM_URL = '/api/psychological-chat/stream'
