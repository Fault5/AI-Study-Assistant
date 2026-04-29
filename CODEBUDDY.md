# CODEBUDDY.md

This file provides guidance to CodeBuddy Code when working with code in this repository.

## Project Overview

AI Study Assistant (AI智能学习助手) — a full-stack application integrating OpenAI-compatible APIs for Q&A chat, exercise generation, wrong question tracking, study summaries, and document parsing. Chinese-language UI.

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.3.8, MyBatis-Plus, Spring Security (JWT), MySQL 8.0, Maven
- **Frontend**: Vue 3.5, Vite 6, Element Plus, Pinia, Vue Router, Axios

## Build & Run Commands

### Backend

```bash
cd backend
mvn clean package -DskipTests          # Build JAR
java -jar target/ai-study-assistant-0.0.1-SNAPSHOT.jar  # Run
```

Maven uses a local repo at `.m2/repository` (configured in `.mvn-settings.xml`).

### Frontend

```bash
cd frontend
npm install          # Install dependencies
npm run dev          # Dev server on port 5173 (proxies /api and /uploads to backend at :8080)
npm run build        # Production build → frontend/dist/
```

### Tests

No test framework is currently set up. Backend has `spring-boot-starter-test` in pom.xml but no test classes. Frontend has no test runner installed.

## Environment Variables

Backend config (in `application.yml`) uses these env vars with defaults:

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/ai_study_assistant?...` | MySQL connection |
| `DB_USERNAME` | `root` | DB user |
| `DB_PASSWORD` | `root` | DB password |
| `JWT_SECRET` | `change-this-secret-...` | JWT signing key (must change for prod) |
| `UPLOAD_DIR` | `./uploads` | File upload root |
| `INSTALL_LOCK_FILE` | `data/install.lock` | Install wizard lock |
| `ADMIN_INIT_USERNAME` | `admin` | Default admin username |
| `ADMIN_INIT_PASSWORD` | `Admin@123456` | Default admin password |
| `COS_SECRET_ID` | *(empty)* | Tencent Cloud COS SecretId (set to enable COS storage) |
| `COS_SECRET_KEY` | *(empty)* | Tencent Cloud COS SecretKey |
| `COS_BUCKET` | *(empty)* | COS bucket name |
| `COS_REGION` | *(empty)* | COS region (e.g. `ap-guangzhou`) |
| `COS_BASE_URL` | *(empty)* | Custom COS access URL (optional, auto-generated if empty) |

## Architecture

### Backend — Modular Monolith

Package: `com.example.aistudyassistant` under `backend/src/main/java/`

- **`common/`** — `ApiResponse<T>` (standardized JSON envelope with code/message/data), `BusinessException`, `GlobalExceptionHandler`, `PageResult`, `storage/` (FileStorageService interface with COS and local implementations)
- **`config/`** — Spring configs: Security filter chain (JWT + CORS), MyBatis-Plus, Caffeine cache, WebClient/RestClient for AI API, password encoder, install filter
- **`modules/`** — Feature modules, each with `controller/`, `dto/`, `entity/`, `mapper/`, `service/`:
  - **auth** — Login/register, JWT (access 2h + refresh 7d), captcha, email OTP, password reset
  - **user** — User CRUD, avatar upload, password changes
  - **admin** — Admin-only: user management, AI config CRUD
  - **ai** — AI model config, gateway client (OpenAI-compatible API calls), JSON response parsing
  - **qa** — Q&A sessions + messages, streaming AI responses
  - **exercise** — AI-generated exercises (multiple choice + essay), evaluation, Excel export
  - **wrongquestion** — Wrong question book, deduplication (MD5 of userId:stem), spaced repetition, weak point analysis, Excel export
  - **summary** — Auto-generated study summaries (daily/weekly/monthly), scheduled via `SummaryScheduler`
  - **subject** — Subject management
  - **document** — Upload with PDF parsing (PDFBox), AI summarization
  - **email** — SMTP config CRUD, email sending
  - **dashboard** — Admin stats (user counts, activity) and student stats (personal)
  - **studyrecord** — Study activity logging
  - **install** — First-time setup wizard (DB test, schema init via `init.sql`, lock file creation)

**Auth flow**: JWT stateless — `JwtAuthenticationFilter` validates Bearer tokens. Public: `/api/auth/**`, `/api/install/**`, `/uploads/**`, Swagger. Admin: `/api/admin/**` requires ADMIN role.

**File storage**: `FileStorageService` interface with two implementations — `CosFileStorageService` (activated when `COS_SECRET_ID` is set) and `LocalFileStorageService` (fallback). Avatar and document uploads go through this abstraction. When COS is configured, files are stored in COS and DB stores full COS URLs; otherwise files are saved locally and DB stores `/uploads/...` relative paths.

**API convention**: All responses use `ApiResponse<T>` envelope. Swagger UI at `/swagger-ui.html`.

### Frontend — Vue 3 SPA

Under `frontend/src/`:

- **`api/`** — Axios modules per domain. Base instance in `request.js` auto-injects JWT, handles 401 with refresh token retry and concurrent refresh queue
- **`store/`** — Single Pinia store (`auth.js`) for tokens + user profile (persisted in localStorage)
- **`router/`** — Role-based routes:
  - Public: `/login`, `/register`, `/forgot-password`, `/install`
  - Student (USER/ADMIN): `/student/dashboard`, `/student/qa`, `/student/exercise`, `/student/wrong`, `/student/summary`, `/student/record`, `/student/profile`, `/student/documents`
  - Admin only: `/admin/dashboard`, `/admin/users`, `/admin/ai-config`, `/admin/subjects`, `/admin/email-config`
- **`layouts/`** — `StudentLayout.vue` and `AdminLayout.vue` (role-based shells)
- **`views/`** — Page components organized by role (`admin/`, `auth/`, `install/`, `student/`)
- **`components/`** — Shared components

**Install wizard**: First visit auto-redirects to `/install` if no lock file; after install, `/install` is blocked.

**Path alias**: `@` → `src/`

### Database

MySQL 8.0, 15 tables. Schema is in `docs/sql/init.sql` (full) and `docs/sql/alter_study_summary.sql` (incremental). Auto-initialized by the install wizard — no manual schema setup needed for new deployments.

## Key Conventions

- Backend API prefix: `/api/` (both backend and frontend proxy use this prefix — no rewrite)
- MyBatis-Plus: underscore-to-camelCase mapping enabled, auto-increment IDs
- Jackson: `non_null` serialization (null fields omitted from API responses)
- File upload limit: 20MB per file, 21MB per request
- Frontend uses Element Plus components throughout
