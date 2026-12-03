# IntelliLearn Agent Platform

IntelliLearn is a full-stack education AI platform built on RuoYi-Vue 3.9.2. It connects learning conversations, specialist agents, generated resources, practice sessions, learner profiles, and study reports in a student workspace.

[![CI](https://github.com/shibocao797-max/intellilearn-agent-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/shibocao797-max/intellilearn-agent-platform/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.3-6DB33F)](https://spring.io/projects/spring-boot)
[![Student UI](https://img.shields.io/badge/Student%20UI-Vue%203-42B883)](https://vuejs.org/)

## Learning Workflow

1. Ask a question, describe a study goal, or attach learning material.
2. The backend identifies the intent and selects specialist agents.
3. Agents generate answers and resources, with quality review and revision when needed.
4. Follow execution through server-sent events (SSE) or persisted asynchronous task events.
5. Practice with generated questions, review evidence, and confirm profile conclusions or study plans.

This is a learning aid, not a substitute for a teacher. Model-generated content can be incorrect. Review important claims and recommendations before relying on them.

## Features

| Area | Capabilities |
| --- | --- |
| Learning conversations | Regular and streaming chat, session history, learning attachments, speech transcription integration |
| Agent execution | Intent routing, specialist coordination, progress events, quality checks, resource delivery |
| Asynchronous tasks | Creation, active-task recovery, ordered events, cancellation, idempotency keys |
| Learning resources | Documents, code examples, mind maps, questions, images, videos, and animations |
| Practice | Filtering, resumable sessions, saved answers and position, results, and incorrect-answer review |
| Learner profiles | Evidence-backed dimensions and explicit confirmation or rejection of proposed conclusions |
| Reports and plans | Summary and detailed reports, plan generation, confirmation, updates, and archiving |
| Administration | RuoYi users, roles, menus, departments, dictionaries, notices, settings, and monitoring |

Feature availability depends on the configured model, storage, and optional media providers. Application UI defaults to Simplified Chinese through dedicated locale resources. Model instructions are written in English and request Simplified Chinese learner-facing prose by default, while respecting explicit language requests. Source comments, public documentation, and synthetic seed content remain English. Existing multilingual user input, spreadsheet imports, and stored data remain compatible. Locale resources and seed scripts do not retroactively translate stored records or generated learning content. Actual provider language adherence and remaining fixed generation templates require separate acceptance.

## Architecture

```mermaid
flowchart LR
    Student[Student UI Vue 3] -->|REST and SSE| API[Spring Boot API]
    API --> Tasks[Chat or asynchronous tasks]
    Tasks --> Router[Intent analysis and routing]
    Router --> Agents[Specialist agents]
    Agents --> Review[Quality checks and revision]
    Review --> Resources[Answers and learning resources]
    Resources --> Student
    Router --> Evidence[Profiles and learning evidence]
    Evidence --> Reports[Reports and study plans]
    API --> MySQL[(MySQL)]
    API --> Redis[(Redis)]
    API --> Storage[(Local files or MinIO)]
    API --> Models[OpenAI-compatible model providers]
    Admin[Admin UI Vue 2] -->|REST| API
```

The chat and asynchronous-task entry points call `EducationGraphBuilder.executeWithProgress`. This executor coordinates intent analysis, profile handling, agent execution, review, study paths, and result aggregation through progress callbacks. LangChain4j provides model integration. The project also includes LangGraph4j state-graph components; the dependency does not mean every production request executes through `CompiledGraph.invoke` or `CompiledGraph.stream`.

The lightweight RAG implementation uses the MySQL knowledge table, an in-process embedding index, and keyword fallback. Its default vector candidate limit is 80 chunks. It is not a production-scale external vector database; retrieval coverage and quality require evaluation before expanding the knowledge corpus.

## Technology Stack

| Layer | Technologies |
| --- | --- |
| Backend | Java 17, Spring Boot 4.0.3, Spring MVC |
| Security | Spring Security, JWT, user-scoped business queries |
| Persistence | MyBatis Spring Boot 4.0.1, MySQL 8, Druid |
| AI | LangChain4j 1.15.1, LangGraph4j 1.8.17, OpenAI-compatible APIs |
| Cache and storage | Redis 7, local file storage or optional MinIO |
| Student frontend | Vue 3.5, Vue Router, Vite |
| Admin frontend | Vue 2.6, Vue Router, Vuex, Element UI, Vue CLI |
| Build and tests | Maven, JUnit 5, npm, GitHub Actions |

## Repository Layout

```text
ruoyi-admin/       Application entry point, controllers, and web APIs
ruoyi-system/      Education services, agents, tasks, domain models, and mappers
ruoyi-framework/   Authentication, datasource, Redis, and framework configuration
ruoyi-common/      Shared utilities, responses, exceptions, and annotations
ruoyi-generator/   RuoYi code generation
ruoyi-quartz/      Scheduled jobs
ruoyi-ui/          Administration frontend
edu-ai-vue3/       Student frontend
sql/              English seed data, initialization, and incremental SQL scripts
config/           Local-secret configuration example
scripts/ci/       Repository checks and disposable database validation
docs/             Maintenance and release documentation
docker-compose.yml Local MySQL, Redis, and MinIO dependencies
```

## Prerequisites

- Java 17 and Maven 3.8 or later.
- Node.js compatible with the locked frontend dependencies. Student Vite 8 requires `^20.19.0` or `>=22.12.0`; use Node 22 for this repository's CI and development builds.
- npm.
- Docker Engine or Docker Desktop with Docker Compose for local infrastructure.

## Local Setup

The examples below use Windows PowerShell. Use the equivalent environment-variable syntax on other systems.

### 1. Start Infrastructure

Set dedicated development credentials in the current shell, then start the dependencies:

```powershell
$env:MYSQL_ROOT_PASSWORD = "YOUR_LOCAL_ROOT_PASSWORD"
$env:MYSQL_USER = "edu_app"
$env:MYSQL_PASSWORD = "YOUR_LOCAL_APPLICATION_PASSWORD"
$env:MINIO_ROOT_USER = "minio"
$env:MINIO_ROOT_PASSWORD = "YOUR_LOCAL_MINIO_PASSWORD"
docker compose up -d
```

| Service | Local address |
| --- | --- |
| MySQL | `localhost:3308`, database `ry-vue` |
| Redis | `localhost:6379` |
| MinIO API | `http://localhost:19000` |
| MinIO console | `http://localhost:19001` |

These ports bind to loopback. Compose initializes the SQL scripts only when the MySQL data volume is empty. Do not delete an existing volume to apply an upgrade.

### 2. Configure Secrets

```powershell
Copy-Item config/local-secrets.example.yml config/local-secrets.yml
```

Replace every placeholder in the copied file. Generate a random JWT signing secret of at least 32 characters. Set the application database password to the `MYSQL_PASSWORD` used above and configure the Druid console password. Startup validation rejects missing secrets and known template values. Do not reuse the example values or commit the copied file.

The backend uses a dedicated application account, not MySQL root. Configure the text model and any optional image, video, speech, or MinIO providers you intend to use. Leave `file-storage.type: local` when MinIO is not needed.

### 3. Build and Start the Backend

```powershell
mvn clean verify
java -jar ruoyi-admin/target/ruoyi-admin.jar --server.port=18081
```

The application defaults to port `8080`; the command above uses `18081` to match both frontend development proxies. If using `8080`, update `VITE_BACKEND_TARGET` and the admin `VUE_APP_DEV_API` target accordingly. Windows helpers are available under `bin/`; `bin/run.bat` uses the default application port.

### 4. Start the Student Frontend

```powershell
cd edu-ai-vue3
npm ci
npm run dev
```

Open `http://localhost:5173`. The default `/dev-api` proxy targets `http://localhost:18081`.

### 5. Start the Admin Frontend

```powershell
cd ruoyi-ui
npm ci
npm run dev
```

The admin proxy also targets `http://localhost:18081`. Obtain development account details from your initialization setup and replace initial credentials before exposing any environment to other users.

## Configuration Reference

| Configuration | Location or variable |
| --- | --- |
| Application | `ruoyi-admin/src/main/resources/application.yml` |
| Datasource | `ruoyi-admin/src/main/resources/application-druid.yml` |
| Private local overrides | `config/local-secrets.yml` |
| Database | `MYSQL_URL`, `MYSQL_USERNAME`, `MYSQL_PASSWORD` |
| JWT | `TOKEN_SECRET` |
| Druid console credential | `DRUID_LOGIN_PASSWORD` |
| Text model | `AGNES_TEXT_BASE_URL`, `AGNES_TEXT_API_KEY`, `AGNES_TEXT_MODEL_NAME` |
| Storage mode | `FILE_STORAGE_TYPE`: `local` or `minio` |
| MinIO | `MINIO_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`, `MINIO_BUCKET` |
| Student proxy | `VITE_BACKEND_TARGET` |
| Admin proxy | `VUE_APP_DEV_API` |

See the configuration files and `config/local-secrets.example.yml` for all settings and defaults. Do not include secrets in screenshots, logs, support requests, or CI artifacts.

## Main APIs

Authenticated routes use the existing bearer-token authentication. Controller definitions and OpenAPI provide the full request contracts.

| Feature | Routes |
| --- | --- |
| Chat | `POST /edu/ai/chat`, `POST /edu/ai/chat/stream` |
| Sessions | `GET /edu/ai/sessions`, `POST /edu/ai/session/new`, `GET /edu/ai/conversation/{sessionId}` |
| Tasks | `/edu/ai/tasks`, `/edu/ai/tasks/active`, `/edu/ai/tasks/{taskId}`, event and cancellation routes |
| Profiles | `/edu/profile`, `/edu/profile/detail`, dimension confirmation routes |
| Study plans | `/edu/action-plans`, `/edu/action-plans/current` |
| Practice | `/edu/quiz/questions`, `/edu/quiz/wrong-questions`, `/edu/quiz/sessions` |
| Resources | `/edu/resource/user/list`, `/edu/resource/detail/{id}` |
| Reports | `/edu/report/summary`, `/edu/report/detailed` |
| Attachments | `/edu/ai/attachments` |
| OpenAPI | `/v3/api-docs`, `/swagger-ui.html` |

OpenAPI is disabled by default (`SWAGGER_ENABLED=false`). Enable it only in an appropriate development or protected environment.

## Database Initialization and Upgrades

CI compares this manifest with the actual `sql/` directory:

- `01_ry_20260417.sql`
- `02_ai_init.sql`
- `03_edu_resource.sql`
- `04_sys_attachment.sql`
- `05_quartz.sql`
- `05_repair_media_urls.sql`
- `06_gen_table.sql`
- `07_edu_knowledge.sql`
- `08_edu_user_workspace.sql`
- `09_profile_trust.sql`
- `10_edu_chat_attachment.sql`
- `11_edu_action_plan.sql`
- `12_sys_notice_read_hidden.sql`
- `13_quiz_practice_session.sql`
- `14_quiz_practice_current_position.sql`
- `15_edu_ai_task.sql`
- `16_learner_profile_confirmation.sql`
- `17_quiz_practice_question_snapshot.sql`
- `18_conversation_session.sql`
- `19_edu_user_account_profile.sql`

These are initialization and incremental scripts, **not a general-purpose, safely replayable migration system**. Some contain `DROP TABLE`; others contain direct `ALTER TABLE` statements. Back up an existing database and validate the specific upgrade in a disposable copy. Never replay the entire directory against a database containing important data.

English seed data is intended for new installations and demos. This maintenance release does not connect to or translate your existing database. Stable IDs, permission strings, router paths, and machine-readable enum values remain unchanged.

## Verification

```powershell
python scripts/ci/check-release-content.py
python -m unittest discover -s scripts/ci -p "test_*.py"
mvn --batch-mode verify
```

Build both frontends separately:

```powershell
cd ruoyi-ui
npm ci --ignore-scripts
npm run build:prod
```

```powershell
cd edu-ai-vue3
npm ci --ignore-scripts
npm run build
```

GitHub Actions checks English engineering source, documentation and seed scripts, validated Chinese locale resources, common credential/private-artifact patterns, SQL manifest consistency, Compose configuration, disposable MySQL initialization and compatibility migrations, backend tests and packaging, production Redis Lua/serializer integration, frontend regression tests, and both frontend builds. Chinese UI text belongs in the exact approved `src/locales/zh-CN.json` resource in each frontend; other encoded non-English literals require an exact path and line approval in `scripts/ci/english-compatibility.json`, with a reason for preserving input compatibility or a test fixture. `scripts/ci/validate-mysql-init.sh` uses a disposable MySQL container and does not modify an external database. The Redis integration tests require an explicitly opted-in disposable localhost service through `CONVERSATION_TEST_REDIS_PORT`; they use random test keys and never flush a database.

Conversation context uses bounded, versioned Redis lists with durable-history fallback. Failed cache writes or deletions trigger a bounded process-local bypass to avoid stale reads on that instance; this is not a distributed consistency guarantee. Each successful message append also performs a bounded durable-history query.

A successful build does not prove a complete live deployment. Provider-dependent behavior, cancellation billing boundaries, browser workflows, and production database upgrades still need environment-specific acceptance tests. See the [commercial readiness review](docs/maintenance/2026-12-03-commercial-readiness.md) for the current scope, acceptance gates, and launch blockers, and the [previous release notes](docs/maintenance/2026-12-02-release.md) for the earlier English publication baseline.

## Contributing and Security

See [CONTRIBUTING.md](CONTRIBUTING.md) for contribution and language rules and [SECURITY.md](SECURITY.md) for responsible reporting and deployment precautions.

Default software UI to Simplified Chinese using reviewed locale resources. Keep source comments, model instructions, documentation, SQL seed content, commit messages, pull requests, and GitHub project descriptions in English. Preserve multilingual input and existing data compatibility. Do not commit local secrets, real learner data, database exports, uploaded files, private documents, production logs, or generated build artifacts. Stage reviewed paths explicitly instead of using `git add .`.

## License and Attribution

The platform extends RuoYi-Vue 3.9.2. The root `LICENSE` preserves the upstream MIT license. The upstream project is [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue). Third-party dependencies retain their own licenses.
