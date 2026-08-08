# AI Study Assistant

一个面向学生、教师与管理员的 AI 智能学习助手系统。以 **AI Agent + RAG** 为核心，将 AI 从"被动问答工具"升级为"主动学习规划师"：自动分析学习情况、检索私有资料、生成每日计划与练习、管理复习节奏，并覆盖班级协作与后台管理。

## 项目亮点

- 支持 **学生 / 教师 / 管理员** 三端角色与权限隔离
- **AI Agent（ReAct）**：AI 自动分析学习情况，主动调用领域工具完成问答、规划、生成等任务，前端可视化思考过程与工具调用
- **RAG 检索增强**：上传文档自动解析、分块、向量化，问答与 Agent 基于个人资料作答，且严格按用户隔离
- 覆盖 **AI 问答、智能练习、错题复习、学习总结、每日计划、学习目标、复习提醒、知识点掌握度** 的完整学习闭环
- 内置 **班级、社区、通知、积分、成就、排行榜** 等教学协作能力
- 提供 **AI 模型配置（数据库驱动，聊天与 embedding 分离）**、**登录验证码配置（本地 / 腾讯 / Cloudflare）** 等后台能力
- 前后端分离，支持 **本地开发**、**Docker Compose** 与 **Nginx/宝塔部署**

## 功能总览

### 学生端

- 学习首页与学习统计
- **今日计划**（每日学习任务，支持自动生成与手动刷新）
- **AI 智能助手**（多轮对话、思考过程可视化、工具调用、生成学习计划）
- AI 多轮问答（流式回复、会话导出）
- 智能练习生成与提交（含题库）
- 错题本、掌握标记、复习提醒、导出
- **学习目标**（设定与跟踪学习目标）
- **复习中心**（基于艾宾浩斯/自定义规则的复习任务）
- 学习总结（日 / 周 / 月）
- 学习记录与练习记录
- 文档上传、文档摘要、资料驱动学习（RAG）
- 消息中心、积分与成就系统
- 班级列表、班级详情、班级社区

### 教师端

- 教师仪表盘
- 班级管理、班级详情与成员查看
- 教学通知发送

### 管理端

- 管理后台数据看板
- 用户管理、班级管理
- **AI 模型配置与测试**（多供应商、聊天/embedding 分离配置）
- 学科管理、知识点管理
- **登录验证码配置**（本地 / 腾讯云 / Cloudflare Turnstile）
- 邮件配置、系统通知广播

## 角色与路由

### 学生端路由

- `/student/dashboard` — 学习首页
- `/student/today` — 今日计划
- `/student/agent` — AI 智能助手
- `/student/qa` — AI 问答
- `/student/exercise` — 智能练习
- `/student/wrong` — 错题本
- `/student/goal` — 学习目标
- `/student/review` — 复习中心
- `/student/summary` — 学习总结
- `/student/record` — 学习记录
- `/student/documents` — 文档中心
- `/student/profile` — 个人中心
- `/student/messages` — 消息中心
- `/student/points` — 积分与成就
- `/student/class`、`/student/class/:id`、`/student/class/:id/community` — 班级与社区

### 教师端路由

- `/teacher/dashboard`、`/teacher/class`、`/teacher/class/:id`、`/teacher/notification`

### 管理端路由

- `/admin/dashboard`、`/admin/users`、`/admin/class`
- `/admin/ai-config` — AI 模型配置
- `/admin/subjects`、`/admin/knowledge-points`
- `/admin/login-captcha-config` — 登录验证码配置
- `/admin/email-config`、`/admin/notification`

## 技术栈

### 前端

- Vue 3、Vite 6、Vue Router 4、Pinia、Element Plus、Axios

### 后端

- Spring Boot 3.3.8、Spring Security、MyBatis-Plus、MySQL 8
- **Spring AI 2.0**（`spring-ai-openai` / `spring-ai-client-chat` / `spring-ai-vector-store`）
- JWT、Spring Validation、Spring Mail
- Springdoc OpenAPI / Swagger UI、Caffeine Cache
- Apache PDFBox、EasyExcel、腾讯云 COS SDK、hutool-captcha

## 项目结构

```text
.
├── backend/                  # Spring Boot 后端
│   ├── src/main/java/
│   │   └── .../modules/
│   │       ├── agent/        # AI Agent（ReAct、学习计划、任务记录）
│   │       ├── rag/          # RAG（文档索引、向量检索）
│   │       ├── plan/         # 每日计划
│   │       ├── mastery/      # 知识点掌握度
│   │       ├── goal/         # 学习目标
│   │       ├── ai/           # AI 模型配置、聊天/向量工厂
│   │       ├── exercise/     # 练习与题库
│   │       ├── review/       # 复习任务
│   │       └── ...           # 认证、班级、总结等业务模块
│   ├── src/main/resources/
│   │   ├── db/migration/     # 增量迁移 SQL（agent_tables 等）
│   │   └── sql/init.sql      # 全量初始化 SQL
│   └── pom.xml
├── frontend/                 # Vue 3 前端
│   ├── src/api/              # 接口封装
│   ├── src/views/            # 页面视图（含 agent / plan / goal / review）
│   ├── src/router/           # 路由配置（含角色鉴权）
│   └── package.json
├── docs/
│   └── sql/                  # 初始化与增量 SQL 脚本
├── docker-compose.yml        # MySQL + 后端 + Nginx 容器编排
└── .env.example              # 环境变量模板
```

## 环境要求

### 开发环境

- Node.js 18+、npm 9+
- JDK 21、Maven 3.9+
- MySQL 8.0+

### 默认端口

- 前端开发服务：`5173`
- 后端服务：`8080`
- MySQL：`3306`

## 本地开发

### 1. 启动 MySQL

```sql
CREATE DATABASE ai_study_assistant CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

如需全量初始化数据，可执行：

```bash
mysql -u root -p ai_study_assistant < docs/sql/init.sql
```

如果从旧版本升级，按顺序执行 `docs/sql/` 下的增量迁移脚本（见"数据库迁移"一节）。

### 2. 配置后端环境变量

后端通过环境变量读取数据库、JWT、上传目录与对象存储配置。开发时可直接在系统环境变量中设置，或在运行前注入：

```bash
export DB_USERNAME=root
export DB_PASSWORD=your_password
export JWT_SECRET=your_long_random_secret
```

关键配置项见下文"环境变量说明"。

### 3. 启动后端

```bash
mvn -f backend/pom.xml spring-boot:run
```

### 4. 启动前端

```bash
npm --prefix frontend install
npm --prefix frontend run dev
```

启动后默认访问：

- 前端：`http://localhost:5173`
- Swagger UI：`http://localhost:8080/swagger-ui.html`（需 `SWAGGER_ENABLED=true`）
- OpenAPI：`http://localhost:8080/v3/api-docs`

## 构建

### 前端构建

```bash
npm --prefix frontend run build
```

产物输出到 `frontend/dist/`。

### 后端构建

```bash
mvn -f backend/pom.xml clean package -DskipTests
```

产物输出到 `backend/target/ai-study-assistant-0.0.1-SNAPSHOT.jar`。

## Docker Compose 启动

项目根目录的 `docker-compose.yml` 编排了 `mysql`、`backend`、`frontend` 三个服务：

```bash
docker compose up -d --build
```

编排说明：

- MySQL 初始化脚本来自 `docs/sql/init.sql`，仅绑定 `127.0.0.1:3306`，不对外暴露
- 后端容器暴露 `8080`
- 前端 Nginx 容器暴露 `80` 与 `443`，并通过 `/api` 反向代理后端（同源，无需跨域）
- 上传目录通过卷挂载在前后端间共享

## 环境变量说明

后端 `backend/src/main/resources/application.yml` 中的关键配置如下。

| 变量名 | 说明 | 默认值/示例 |
|---|---|---|
| `DB_URL` | MySQL 连接地址 | `jdbc:mysql://localhost:3306/ai_study_assistant?...` |
| `DB_USERNAME` | 数据库用户名 | 空 |
| `DB_PASSWORD` | 数据库密码 | 空 |
| `JWT_SECRET` | JWT 签名密钥 | 空 |
| `JWT_EXPIRATION_SECONDS` | Access Token 过期时间 | `7200` |
| `JWT_REFRESH_EXPIRATION_SECONDS` | Refresh Token 过期时间 | `604800` |
| `UPLOAD_DIR` | 上传目录 | `./uploads` |
| `COS_SECRET_ID` | 腾讯云 COS SecretId | 空 |
| `COS_SECRET_KEY` | 腾讯云 COS SecretKey | 空 |
| `COS_BUCKET` | COS Bucket | 空 |
| `COS_REGION` | COS 区域 | 空 |
| `COS_BASE_URL` | COS 访问基础地址 | 空 |
| `ADMIN_INIT_USERNAME` | 初始管理员用户名 | `admin` |
| `ADMIN_INIT_PASSWORD` | 初始管理员密码 | 空 |
| `SWAGGER_ENABLED` | 是否开放 Swagger / API 文档 | `false` |
| `CORS_ENABLED` | 是否启用跨域（默认关闭，同源部署无需开启） | `false` |
| `CORS_ALLOWED_ORIGINS` | 允许的跨域来源（`CORS_ENABLED=true` 时生效） | `http://localhost:5173,http://localhost:80` |

> 前端 `.env.development`、`.env.production` 仅包含 API 地址与 ICP 备案信息，无敏感配置。

## AI 模型与 RAG 配置

### AI 模型配置（数据库驱动）

AI 配置存储在数据库 `ai_model_config` 表，由管理员在后台 `/admin/ai-config` 维护，无需改代码重启。与 OpenAI 兼容的任意供应商（OpenAI、DeepSeek、GLM、Qwen 等）均可接入，通过以下字段配置：

- `baseUrl` / `apiKey` / `modelName` — 聊天模型
- `embeddingModel` / `embeddingBaseUrl` / `embeddingApiKey` — embedding 模型（为空时复用聊天配置）
- `temperature` / `maxTokens` — 生成参数
- `enabled` — 启用状态（仅启用且唯一可用的配置生效）

聊天模型与 embedding 模型支持分离配置：如 RAG 需要一个独立的 embedding 模型，可在同一条配置中单独指定。

### RAG 检索

文档上传后自动完成「解析（PDF / Word / 文本）→ 分块 → embedding 向量化 → 入库」。检索时：

- 基于向量相似度召回相关片段（默认 top-K=5，相似度阈值 `0.35`）
- 检索过滤表达式始终携带 `userId`，即使参数错误也不可能检索到其他用户的资料
- 召回片段作为上下文注入 AI 问答与 Agent 推理

## 数据库迁移

首次部署执行全量脚本 `docs/sql/init.sql`。已有数据升级时，按顺序执行增量脚本：

| 脚本 | 内容 |
|---|---|
| `add_agent_tables.sql` | Agent 任务与学习计划表 |
| `add_embedding_model_column.sql` | AI 配置增加 embedding 模型列 |
| `add_embedding_separate_config.sql` | embedding 独立 baseUrl/apiKey |
| `add_phase0_data_fixes.sql` | 数据修复 |
| `add_phase_a_knowledge_point_normalization.sql` | 知识点规范化 |
| `add_phase_b_question_bank.sql` | 题库 |
| `add_phase_c_daily_plan.sql` | 每日计划 |
| `add_phase_d_score_goal.sql` | 学习目标 |
| `alter_login_captcha_config.sql` | 登录验证码配置表 |

## API 与认证能力

### 认证相关能力

- 用户注册、账号密码登录、邮箱验证码登录
- 刷新 Token、图形验证码、邮箱验证码发送、邮箱验证码重置密码
- **登录验证码模式可配置**：本地图片验证码 / 腾讯云验证码 / Cloudflare Turnstile（管理员后台配置）

### 主要 API

- `POST /api/agent/chat` — AI Agent 对话（自动调用工具、返回思考过程）
- `GET/POST /api/plan/*` — 今日计划查询 / 生成 / 历史
- `GET/POST/PUT /api/goals/*` — 学习目标管理
- 认证、问答、练习、错题、总结、文档、班级、统计等接口见 Swagger 文档

## 部署说明

### Nginx / 宝塔部署

- 前端采用 Vue Router history 模式，生产环境需配置 Nginx 回退到 `index.html`
- 参考 `frontend/nginx.conf`：含 `/api` 反向代理、安全响应头、Gzip、静态资源缓存与 SPA 回退
- 前端开发代理默认将 `/api` 与 `/uploads` 转发到 `http://127.0.0.1:8080`

### 部署注意事项

- `backend/pom.xml` 配置的 Java 版本为 **21**，部署环境需保持一致
- 生产环境务必设置强 `JWT_SECRET` 与 `ADMIN_INIT_PASSWORD`，不要使用占位默认值
- 前端与后端部署在同一域名下（经 Nginx 反代 `/api`）时，保持 `CORS_ENABLED=false` 即可

## 主要后端模块

- 认证与用户、仪表盘统计
- **AI Agent（ReAct）**、**RAG 文档检索**
- AI 问答、智能练习、题库、错题本
- **每日计划**、**学习目标**、**复习任务**、**知识点掌握度**
- 学习总结、学习记录、文档学习
- 消息与通知、积分与成就
- 班级、班级社区、班级报告
- 学科与知识点、AI 配置管理、登录验证码配置、邮件配置管理

## 安全说明

- **CORS 默认关闭**：前端经 Vite / Nginx 反向代理访问后端，属同源请求，无需跨域；需要时通过 `CORS_ENABLED=true` 显式开启
- **密钥不入库**：数据库、JWT、COS 等凭据全部通过环境变量注入，仓库只提供 `.env.example` 模板
- **Docker 容器非 root 运行**，MySQL 仅绑定本机回环地址
- Nginx 配置了 `X-Frame-Options`、`X-Content-Type-Options`、`Referrer-Policy` 等安全响应头
- 上传文件大小后端默认限制 `20MB`（请求总量 `21MB`），Nginx 侧限制 `50M`

## 使用流程

1. 管理员配置 AI 模型（聊天 + embedding）、学科、知识点与邮件能力
2. 学生注册并登录
3. 通过 AI Agent / 问答 / 文档学习进入学习主题
4. 由 Agent 或手动生成每日计划与学习目标，将学习内容转成练习并沉淀错题
5. 通过复习中心按节奏复习，通过学习总结与掌握度回顾薄弱点
6. 在班级、社区、通知与成就体系中形成持续学习闭环

## 补充说明

- 本项目为前后端分离架构，前端与后端可独立部署
- 前端使用 Vue Router history 模式，生产环境需正确配置 Nginx 回退到 `index.html`
- 如果接入腾讯云 COS，可通过环境变量切换文件访问基础地址

## License

当前仓库未声明独立 License 文件；如需开源发布到 GitHub，建议在发布前补充合适的许可证。
