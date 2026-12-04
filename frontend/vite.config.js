import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    proxy: {
      '/api': {
        // 指向真实后端；可用 VITE_PROXY_TARGET 覆盖（便于临时联调其他端口）
        target: process.env.VITE_PROXY_TARGET || 'http://localhost:1236',
        changeOrigin: true
      },
      // 上传文件等静态资源也走代理，保证开发环境同源
      '/uploads': {
        target: process.env.VITE_PROXY_TARGET || 'http://localhost:1236',
        changeOrigin: true
      }
    }
  }
})
