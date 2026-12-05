<div align="center">

# 心屿 · 心理健康 AI 助手

**一个前后端一体、开箱即用的企业级心理健康服务平台**

基于 Spring Boot + Vue 3，集成大模型对话、情绪日记洞察、心理知识库与数据可视化分析

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-green.svg)](https://spring.io/)
[![Vue](https://img.shields.io/badge/Vue-3.5-brightgreen.svg)](https://vuejs.org/)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

</div>

---

## 📖 项目简介

心屿是一个面向心理健康场景的 AI 助手平台。用户可以与 AI 进行心理疏导对话、记录情绪日记并获得智能洞察、浏览心理科普知识；管理员可以通过后台管理内容、查看咨询记录与数据分析。

项目的核心特色是**把 AI 能力工程化落地**——不是简单调一次 API 返回文本，而是围绕大模型做了提示词管理、结构化输出、流式响应、历史会话隔离与异常降级。

> ⚠️ **免责声明**：本平台的 AI 对话仅用于情绪疏导与心理科普，不能替代专业心理咨询或医疗诊断。如有严重心理困扰，请及时寻求专业机构帮助。

---

## ✨ 核心功能

### 用户端

| 功能 | 说明 |
| --- | --- |
| 🤖 AI 心理对话 | 基于硅基流动 DeepSeek 模型，支持 SSE 流式输出、多轮上下文记忆、会话历史持久化 |
| 📔 情绪日记 | 记录每日情绪，AI 自动生成结构化洞察（情绪趋势、触发因素、建议） |
| 📚 心理知识库 | 分类浏览心理科普文章，支持富文本排版与全文检索 |
| 👤 个人中心 | 资料维护、头像上传、密码修改 |

### 管理端

| 功能 | 说明 |
| --- | --- |
| 📊 数据看板 | 用户、咨询、日记、文章等核心指标可视化（ECharts） |
| 📝 内容管理 | 文章的创建、编辑、发布、删除（wangEditor 富文本） |
| 💬 咨询管理 | 查看咨询会话与消息记录 |
| 🔍 数据分析 | 用户增长、情绪分布等多维度统计 |

---

## 🏗️ 技术架构

```
┌─────────────────────────────────────────────────┐
│                  前端 (Vue 3)                    │
│  Vite · Element Plus · Pinia · Vue Router · ECharts │
└──────────────────────┬──────────────────────────┘
                       │ HTTP / SSE（同源 /api）
┌──────────────────────▼──────────────────────────┐
│              后端 (Spring Boot 4.1)             │
│  Spring Security · JWT · MyBatis-Plus · Spring AI │
├──────────────────────────────────────────────────┤
│  Controller → Service → Mapper → MySQL 8        │
│  AIService（提示词 / 结构化输出 / 流式响应）      │
└──────────────────────┬──────────────────────────┘
                       │
              ┌────────▼────────┐
              │  MySQL + 硅基流动 │
              └─────────────────┘
```

**设计理念**：前后端最终打包成**一个 jar**，由后端统一托管前端静态资源，页面与接口同源，无跨域问题。

---

## 📁 目录结构

```
mental-health-assistant/
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/com/itzw/assistant/
│   │   ├── AIService/          # AI 能力（对话 / 情绪洞察 / 提示词）
│   │   ├── controller/         # 8 个 REST 控制器
│   │   ├── service/            # 业务服务
│   │   ├── mapper/             # MyBatis-Plus 数据访问
│   │   ├── entity/ DTO/ config/ common/  # 实体 / DTO / 配置 / 通用
│   │   └── heartbeat/          # 本机自动停机（生产 profile 关闭）
│   ├── src/main/resources/
│   │   ├── application.yml           # 主配置（敏感值走环境变量）
│   │   ├── application-prod.yml      # 生产配置
│   │   ├── application-example.yml   # 配置范本
│   │   └── static/                   # 前端构建产物（单 jar 托管）
│   └── pom.xml
├── frontend/                   # Vue 3 前端
│   ├── src/
│   │   ├── views/              # 12 个页面
│   │   ├── components/         # 通用组件
│   │   ├── api/ router/ stores/ utils/
│   │   └── style.css           # 设计 token（主题色集中管理）
│   └── package.json
├── docs/database/              # 建表脚本 + 干净演示数据
│   ├── schema.sql              # 6 张表结构
│   └── seed.sql                # 演示账号 + 科普文章（无真实隐私数据）
├── build.bat / build.sh        # 一键构建（前端 → static → jar）
├── start.bat                   # 一键启动
├── LICENSE                     # MIT 许可证
└── README.md
```

---

## 🚀 快速开始

### 环境要求

- **JDK 21**（注意：如果系统 JAVA_HOME 指向 JDK 8，编译会失败）
- **MySQL 8**
- **Node.js 18+**
- Maven 3.6+（或用项目自带的 `mvnw`）

### 1. 准备数据库

```sql
CREATE DATABASE mental_health DEFAULT CHARACTER SET utf8mb4;
-- 建议创建最小权限专用账号，仅授予 mental_health 库的增删改查
CREATE USER 'xinyu_app'@'localhost' IDENTIFIED BY '你的口令';
GRANT ALL PRIVILEGES ON mental_health.* TO 'xinyu_app'@'localhost';
```

导入仓库自带的建表脚本与干净演示数据：

```bash
mysql -uroot -p mental_health < docs/database/schema.sql
mysql -uroot -p mental_health < docs/database/seed.sql
```

`seed.sql` 只含演示账号与正规心理科普文章，不含任何真实咨询记录或情绪日记。

**演示账号**（密码均为 `demo123456`）：

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 管理员 | `demo_admin` | `demo123456` |
| 普通用户 | `demo_user` | `demo123456` |

### 2. 配置数据库口令（本地启动）

项目出于安全考虑，代码里只有占位符 `CHANGE_ME`，真实口令通过本地文件提供（**这些文件已 gitignore，不会上传 GitHub**）：

| 文件 | 内容 | 用途 |
| --- | --- | --- |
| `backend/.db-password` | 数据库口令明文 | `start.bat` 自动读取 |
| `backend/.ai-key` | 硅基流动 API Key | `start.bat` 自动读取，AI 功能需要 |

在你的本地创建这两个文件即可，之后**双击 `start.bat` 就能启动**，不用手动设环境变量。

**如果要在 IDEA 里直接点运行**，用 `local` profile：
- Run Configuration → Active profiles 填 `local`
- 或命令行：`mvnw spring-boot:run -Dspring-boot.run.profiles=local`
- 本地口令配置放在 `backend/src/main/resources/application-local.yaml`（同样已 gitignore）

> 完整变量说明见 [`backend/src/main/resources/application-example.yml`](backend/src/main/resources/application-example.yml)
> 部署到服务器时用 prod profile，走环境变量注入，不加载本地文件。

### 3. 一键构建 + 启动

```bash
# Windows
build.bat        # 前端 build → 复制 dist 到 static → 后端 package
start.bat        # 启动 jar（prod profile，关闭自动停机）
```

或者手动分步：

```bash
cd frontend
npm install
npm run build                          # 产物在 frontend/dist
cp -r dist/* ../backend/src/main/resources/static/

cd ../backend
mvnw package -DskipTests
java -jar target/assistant-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

访问 `http://localhost:1236` 即可看到完整站点。

### 4. 本地开发模式（前后端分离热更新）

```bash
# 终端 1：启动后端
cd backend && mvnw spring-boot:run

# 终端 2：启动前端（/api 与 /uploads 自动代理到 localhost:1236）
cd frontend && npm run dev
```

---

## 🔐 安全设计

| 项目 | 做法 |
| --- | --- |
| 数据库口令 | 代码中只有占位符 `CHANGE_ME`，真实值通过 `DB_PASSWORD` 环境变量注入 |
| AI API Key | 不写进仓库，通过 `AI_API_KEY` 注入；默认占位符保证服务可启动 |
| JWT 密钥 | 通过 `JWT_SECRET` 注入；未配置时启动随机生成，重启后登录态失效 |
| 权限控制 | Spring Security + JWT 过滤器；管理端接口在 Service 层校验角色 |
| 全局异常 | `@RestControllerAdvice` 统一处理，不向前端暴露堆栈 |
| 上传文件 | 限制 10MB；存于 `uploads/`（已 gitignore），通过静态映射访问 |
| 日志 | 生产保持 info，避免 MyBatis 把含密码哈希的 SQL 参数打进日志 |

---

## 🧪 测试

```bash
cd backend
mvnw test
```

（测试体系正在完善中）

---

## 📸 界面预览

> 截图占位 —— 补充后替换下面的链接

| 页面 | 预览 |
| --- | --- |
| 首页 | `docs/screenshots/home.png` |
| AI 心理对话 | `docs/screenshots/consultation.png` |
| 情绪日记洞察 | `docs/screenshots/emotion-diary.png` |
| 数据看板 | `docs/screenshots/dashboard.png` |

---

## 📄 许可证

MIT License · 详见 [LICENSE](LICENSE)

---

<div align="center">

**心屿 · 用技术守护每一份情绪**

</div>
