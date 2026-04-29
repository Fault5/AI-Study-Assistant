# AI Study Assistant

一个面向学生、教师与管理员的 AI 智能学习助手系统，提供 AI 问答、智能练习、错题复习、学习总结、文档学习、班级协作与后台管理等完整能力。

## 项目亮点

- 支持 **学生 / 教师 / 管理员** 三端角色与权限隔离
- 提供 **AI 多轮问答**、**智能练习生成**、**错题本复习**、**学习总结** 的学习闭环
- 支持 **文档上传与 AI 摘要**，把资料直接转成问答与练习入口
- 内置 **班级、社区、挑战、排行榜、通知** 等教学协作能力
- 提供 **AI 模型配置**、**学科与知识点管理**、**邮件配置** 等后台能力
- 前后端分离，支持 **本地开发**、**Docker Compose** 和 **Nginx/宝塔部署**

## 功能总览

### 学生端

- 学习首页与学习统计
- AI 智能问答（多轮会话、流式回复、会话导出）
- 智能练习生成与提交
- 错题本、掌握标记、复习提醒、导出
- 学习总结（日 / 周 / 月）
- 学习记录与练习记录
- 文档上传、文档摘要、资料驱动学习
- 消息中心
- 积分与成就系统
- 班级列表、班级详情、班级社区

### 教师端

- 教师仪表盘
- 班级管理
- 班级详情与成员查看
- 教学通知发送

### 管理端

- 管理后台数据看板
- 用户管理
- 班级管理
- AI 模型配置与测试
- 学科管理
- 知识点管理
- 邮件配置
- 系统通知广播

## 角色与路由

### 学生端路由

- `/student/dashboard`
- `/student/qa`
- `/student/exercise`
- `/student/wrong`
- `/student/summary`
- `/student/record`
- `/student/profile`
- `/student/documents`
- `/student/messages`
- `/student/points`
- `/student/class`
- `/student/class/:id`
- `/student/class/:id/community`

### 教师端路由

- `/teacher/dashboard`
- `/teacher/class`
- `/teacher/class/:id`
- `/teacher/notification`

### 管理端路由

- `/admin/dashboard`
- `/admin/users`
- `/admin/class`
- `/admin/ai-config`
- `/admin/subjects`
- `/admin/knowledge-points`
- `/admin/email-config`
- `/admin/notification`

## 技术栈

### 前端

- Vue 3
- Vite 6
- Vue Router 4
- Pinia
- Element Plus
- Axios

### 后端

- Spring Boot 3.3.8
- Spring Security
- MyBatis-Plus
- MySQL 8
- JWT
- Spring Validation
- Spring Mail
- Springdoc OpenAPI / Swagger UI
- Caffeine Cache
- Apache PDFBox
- EasyExcel
- 腾讯云 COS SDK

## 项目结构

```text
.
├── backend/                # Spring Boot 后端
│   ├── src/main/java/      # 业务代码
│   ├── src/main/resources/ # 配置与 MyBatis XML
│   └── pom.xml
├── frontend/               # Vue 3 前端
│   ├── src/api/            # 接口封装
│   ├── src/views/          # 页面视图
│   ├── src/router/         # 路由配置
│   └── package.json
├── docs/                   # 补充文档与 SQL
│   ├── deployment-baota.md
│   └── sql/init.sql
├── docker-compose.yml      # 容器编排
└── nginx.txt               # Nginx 部署配置样例
```

## 环境要求

### 开发环境

- Node.js 18+
- npm 9+
- JDK 21
- Maven 3.9+
- MySQL 8.0+

### 默认端口

- 前端开发服务：`5173`
- 后端服务：`8080`
- MySQL：`3306`

## 本地开发

### 1. 启动 MySQL

创建数据库：

```sql
CREATE DATABASE ai_study_assistant CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

如果需要初始化数据，可执行：

```bash
mysql -u root -p ai_study_assistant < docs/sql/init.sql
```

### 2. 配置后端环境变量

后端主要从环境变量读取数据库、JWT、上传目录和对象存储配置。开发时可直接在系统环境变量中设置，或按你自己的方式注入运行环境。

关键配置项见下文“环境变量说明”。

### 3. 启动后端

```bash
mvn -f backend/pom.xml spring-boot:run
```

也可以先编译：

```bash
mvn -f backend/pom.xml clean compile
```

### 4. 启动前端

```bash
npm --prefix frontend install
npm --prefix frontend run dev
```

启动后默认访问：

- 前端：`http://localhost:5173`
- Swagger UI：`http://localhost:8080/swagger-ui.html`
- OpenAPI：`http://localhost:8080/v3/api-docs`

## 构建

### 前端构建

```bash
npm --prefix frontend run build
```

构建产物输出到：

```text
frontend/dist/
```

### 后端构建

```bash
mvn -f backend/pom.xml clean package -DskipTests
```

构建产物输出到：

```text
backend/target/ai-study-assistant-0.0.1-SNAPSHOT.jar
```

## Docker Compose 启动

项目根目录已提供 `docker-compose.yml`，包含以下服务：

- `mysql`
- `backend`
- `frontend`

直接启动：

```bash
docker compose up -d --build
```

默认编排说明：

- MySQL 初始化脚本来自 `docs/sql/init.sql`
- 后端容器暴露 `8080`
- 前端容器暴露 `80` 与 `443`
- 上传目录通过卷挂载共享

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

> 说明：仓库中存在前端 `.env.development`、`.env.production` 以及其他环境文件。本 README 仅说明用途，不会对这些文件做删除或改写建议。

## API 与认证能力

### 认证相关能力

后端已实现：

- 用户注册
- 账号密码登录
- 邮箱验证码登录
- 刷新 Token
- 图形验证码
- 邮箱验证码发送
- 通过邮箱验证码重置密码

### 文档接口

- Swagger UI：`/swagger-ui.html`
- OpenAPI JSON：`/v3/api-docs`

## 部署说明

### Nginx / 宝塔部署

仓库已提供相关部署资料：

- 宝塔部署文档：[`docs/deployment-baota.md`](docs/deployment-baota.md)
- Nginx 配置样例：[`nginx.txt`](nginx.txt)

### 部署注意事项

- `docs/deployment-baota.md` 中存在旧的“安装向导”描述，但当前前端路由中未看到 `/install` 页面入口；部署时请优先以当前代码和实际接口为准
- `backend/pom.xml` 当前配置的 Java 版本为 **21**，部署环境建议与代码保持一致
- 前端开发代理默认将 `/api` 与 `/uploads` 转发到 `http://127.0.0.1:8080`

## 主要后端模块

后端控制器覆盖的主要业务包括：

- 认证与用户
- 仪表盘统计
- AI 问答
- 智能练习
- 错题本
- 学习总结
- 学习记录
- 文档学习
- 消息与通知
- 积分与成就
- 班级、班级社区、班级报告
- 学科与知识点
- AI 配置管理
- 邮件配置管理

## 适合 GitHub 展示的使用流程

1. 管理员配置 AI 模型、学科、知识点与邮件能力
2. 学生注册并登录系统
3. 通过 AI 问答或文档学习进入学习主题
4. 将学习内容转成练习并生成错题沉淀
5. 通过学习总结回顾近期学习重点
6. 在班级、社区、通知与挑战体系中形成持续学习闭环

## 补充说明

- 本项目为前后端分离架构，前端与后端可以独立部署
- 前端使用 Vue Router history 模式，生产环境需要正确配置 Nginx 回退到 `index.html`
- 文件上传大小在后端默认限制为 `20MB`，请求总大小默认限制为 `21MB`
- 如果接入腾讯云 COS，可通过环境变量切换文件访问基础地址

## License

当前仓库未声明独立 License 文件；如需开源发布到 GitHub，建议在发布前补充合适的许可证。