# 心屿 · 前端（Vue 3）

这是心屿项目的前端部分。项目完整说明（架构、启动方式、环境变量、安全约定）请见仓库根目录的 [README.md](../README.md)。

## 前端单独开发

```bash
npm install
npm run dev        # /api 与 /uploads 自动代理到后端 http://localhost:1236
```

代理目标可通过环境变量 `VITE_PROXY_TARGET` 覆盖。

## 与后端整合

生产环境前端会被构建并复制到 `backend/src/main/resources/static/`，由后端统一托管，最终只需运行一个 jar。根目录的 `build.bat` / `build.sh` 已自动化这一步。

> 安全提示：任何真实口令、API Key 都不要写在本仓库文件中，一律通过环境变量注入。
