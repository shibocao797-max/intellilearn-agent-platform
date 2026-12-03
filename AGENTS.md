# Repository Guidance

## Project

IntelliLearn is an education AI multi-agent platform extending RuoYi-Vue 3.9.2. Students ask learning questions; the backend routes requests to specialist agents, generates resources, and exposes progress through SSE and asynchronous task events.

## Working Rules

- Use multiple agents for independent work and keep at least one independent audit agent. Do not exceed six child agents or the platform's lower concurrency limit.
- Preserve unrelated local changes. Never stage private documents, real user data, uploads, database exports, logs, secrets, or generated build output.
- Fetch and inspect the latest remote state before editing. Do not overwrite newer remote code with an older local copy.
- Before replacing files on a deployment server, inspect its deployment manifest or index and build and validate the updated files locally.
- Default application UI to Simplified Chinese using the exact reviewed locale resources in `scripts/ci/check-release-content.py`. Keep source comments, model instructions, public documentation, seeded business content, commit messages, pull requests, and GitHub metadata in English. Use English source-message keys and real Chinese values in locale JSON; do not hide translations in escaped literals. Existing multilingual input and stored-data compatibility must not be removed as a shortcut. Encoded compatibility literals require exact reviewed entries in `scripts/ci/english-compatibility.json`.
- Do not rewrite Git history or migrate an existing database without explicit authorization.

## Technology

- Backend: Java 17, Spring Boot 4.0.3, MyBatis Spring Boot 4.0.1.
- AI: LangChain4j 1.15.1 and LangGraph4j 1.8.17; OpenAI-compatible providers.
- Infrastructure: MySQL, Redis, and optional MinIO.
- Student UI: Vue 3 and Vite in `edu-ai-vue3/`.
- Admin UI: Vue 2.6 and Element UI in `ruoyi-ui/`.

## Commands

```bash
mvn test
mvn clean verify
java -jar ruoyi-admin/target/ruoyi-admin.jar --server.port=18081
python scripts/ci/check-release-content.py
python -m unittest discover -s scripts/ci -p 'test_*.py'
```

```bash
cd ruoyi-ui
npm ci
npm run dev
npm run build:prod
```

```bash
cd edu-ai-vue3
npm ci
npm run dev
npm run build
```

Windows helpers are available in `bin/`. Do not infer runtime correctness from compilation alone. Validate authentication, authorization, task events, persistence, and relevant browser flows when changing those contracts.

## Modules

| Module | Responsibility |
| --- | --- |
| `ruoyi-admin` | Application entry point, web controllers, and API endpoints |
| `ruoyi-system` | Education services, AI agents, tasks, domain models, and mappers |
| `ruoyi-framework` | Spring Security, JWT, Redis, datasource, and framework configuration |
| `ruoyi-common` | Shared utilities, annotations, exceptions, and response models |
| `ruoyi-generator` | Code generation |
| `ruoyi-quartz` | Scheduled jobs |

## AI Execution

The primary AI package is `ruoyi-system/src/main/java/com/ruoyi/system/ai/`.

`EducationGraphBuilder.executeWithProgress` is the current chat/task orchestration entry point. It performs intent analysis, selects specialist agents, manages shared `EducationState`, reports progress, and aggregates results. LangGraph4j state-graph components also exist; do not claim all production requests use the compiled graph without checking the actual call path.

Specialists include text replies, documents, quizzes, mind maps, code examples, profile updates, and additional resource/review agents discovered through `ResourceAgentRegistry`. Implement the existing `EduAgent` or `ResourceGenAgent` interface and add `@Component` when extending the registry.

Tools manage profiles, behavior records, generated resources, quizzes, mind maps, and knowledge retrieval. RAG currently uses a local embedding index and keyword fallback; verify candidate limits and provenance before making retrieval quality claims.

## Configuration and Data

- Application settings: `ruoyi-admin/src/main/resources/application.yml`.
- Datasource: `application-druid.yml` under the same directory.
- Private overrides: copy `config/local-secrets.example.yml` to ignored `config/local-secrets.yml` and replace all placeholders.
- Business settings: the `edu.ai` configuration tree.
- SQL: see the exact initialization manifest in the root README.

SQL files mix initialization and incremental changes. Existing volumes do not automatically apply newly added scripts. Do not run the complete SQL directory against an existing database: some scripts drop tables. Back up first and test targeted upgrades against a disposable copy.

## Main API Areas

`/edu/ai`, `/edu/ai/tasks`, `/edu/profile`, `/edu/quiz`, `/edu/resource`, `/edu/report`, `/edu/action-plans`, and `/edu/ai/attachments`.

Consult the actual controllers and OpenAPI for method signatures and authorization. Keep user ownership checks on both read and mutation paths.
