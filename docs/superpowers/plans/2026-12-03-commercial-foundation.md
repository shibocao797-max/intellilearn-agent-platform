# Commercial Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Repair the identified workspace, administration, media and AI-error failures, restore a Chinese software interface, and publish a verified English engineering release.

**Architecture:** Keep existing Vue 3/Vue 2 and Spring module boundaries. Use explicit locale-resource lookups for interface text, account-lifetime guards for asynchronous workspace changes, and ownership/public-error checks at server boundaries.

**Tech Stack:** Java 17, Spring Boot 4.0.3, Vue 3/Vite, Vue 2/Element UI, Node tests, Python unittest, Maven.

**Spec:** `docs/maintenance/2026-12-03-commercial-readiness.md`

## Global Constraints

- Default application UI to Simplified Chinese; keep engineering artifacts and seeded business content in English.
- Preserve multilingual input and API identifiers; Chinese text belongs in exact approved locale JSON files.
- Preserve unrelated files and never publish private data or generated build output.
- Do not rewrite history, deploy production, or migrate an existing database.
- Keep an independent auditor and respect the platform's four-agent concurrency limit.

## Task 1: Preserve Workspace Edits and Account Lifetimes

**Files:** `edu-ai-vue3/src/stores/workspace.js`, `src/components/AppShell.vue`, `src/views/SettingsView.vue`, `tests/workspace.test.js`.

**Interfaces:** Existing workspace store methods remain the caller contract; shell consumes reactive sync status and retry behavior.

- [x] Reproduce failed reads, failed saves, pending-edit retries and late account responses in store-level tests.
- [x] Implement reconciliation/account-lifetime guards and visible synchronization feedback.
- [x] Add explicit action menus and keyboard/focus behavior without changing server identifiers.
- [x] Accept create/rename/delete/cancel and ordinary logout/login journeys in the browser after localization; cover unsynchronized logout state in store regressions.

Validation: `node --test edu-ai-vue3/tests/*.test.js`; failures must preserve recoverable drafts and reject stale writes.

## Task 2: Bound Sensitive Error and Media Paths

**Files:** Resource controller/tool/mapper and tests; graph/task/ASR public-error boundaries and tests in `ruoyi-system` and `ruoyi-admin`.

**Interfaces:** Video polling consumes an owned video resource plus matching stored provider job ID. Public failures expose trusted messages; legitimate content and cancellation stay intact.

- [x] Write and reproduce ownership, job-binding, header and adversarial exception sentinel failures.
- [x] Validate ownership/type/binding before provider calls and constrain SQL updates.
- [x] Replace exception-derived public errors at graph, task, SSE and ASR boundaries.
- [x] Run targeted media/privacy and existing concurrency/cancellation regressions.
- [x] Run full Maven verification after all shared changes settle; separately opt into disposable Redis integration checks.

Validation: `mvn --batch-mode verify`; inspect Surefire failure/error/skip counts and distinguish unavailable external integration checks.

## Task 3: Remove Persistent Admin Request Bodies

**Files:** `ruoyi-ui/src/utils/request.js`, `src/views/register.vue`, `src/views/system/user/index.vue`, `tests/requestPrivacy.test.cjs`.

**Interfaces:** Preserve duplicate-submit rejection, account distinction and explicit opt-out. Password reset never returns the entered password in success text.

- [x] Reproduce stored password bodies and password-echo behavior.
- [x] Replace persistent cache with bounded in-memory comparison and remove the old cache key.
- [x] Mask reset input and render registration notices as text.
- [x] Re-run privacy tests against localized source, including plain-text import notices.
- [x] Accept localized administration login, navigation and account flows in the browser.

Validation: `node --test ruoyi-ui/tests/*.test.cjs`; storage contains no mutation body and duplicate retries still work.

## Task 4: Chinese Locale Resources and Responsive Acceptance

**Files:** Both frontends' `src/locales/zh-CN.json`, locale helpers and explicit call sites; `scripts/ci/check-release-content.py`, its tests and `AGENTS.md`; `edu-ai-vue3/src/views/ChatView.vue` CSS; student `services/http.js`, `services/requestDeadline.js`, and `tests/requestDeadline.test.js`.

**Interfaces:** Locale lookup accepts an English source-message key and named values. JSON resources are flat English-key/string-value objects. Private-path and credential checks apply to locale resources.

- [x] Reproduce checker rejection of legitimate locale JSON, then allow only the two exact resource paths with shape validation.
- [x] Preserve rejection of Chinese source/comments/docs, sibling files and possible credentials.
- [x] Reproduce narrow-screen empty-state overlap and correct intrinsic row sizing.
- [x] Bound ordinary request and response-body lifetimes; test timeout/caller cancellation and preserve streaming behavior.
- [x] Localize student/admin core journeys, validation, dialogs, navigation and library UI without rewriting user data.
- [x] Run locale tests, inspect untranslated copy, and build both frontends.
- [x] Capture desktop, mobile and short-viewport acceptance with current screenshots and geometry.

Validation: `python -m unittest discover -s scripts/ci -p 'test_*.py'`; `python scripts/ci/check-release-content.py`; `npm run build` in student and `npm run build:prod` in admin.

## Task 5: Publish the Reviewed Release

**Files:** Readiness record above, reviewed source/tests, English PR description; no private/unrelated paths.

**Interfaces:** GitHub PR head SHA is the immutable release candidate; all CI checks must succeed on that SHA.

- [x] Review final behavior, evidence and explicit commercial blockers independently.
- [ ] Stage exact reviewed paths and inspect the staged diff plus content scan.
- [ ] Commit, push and attach the English PR to this chat.
- [ ] Wait for full CI; resolve any failures before merging.
- [ ] Merge after green, fetch/synchronize local state, and stop temporary servers.

Validation: inspect PR checks, merge result, remote/local SHAs, clean tracked state and validation ports.

This file records the pre-publication checkpoint. Publication, exact-head CI, merge, and cleanup results must be confirmed from the pull request and final working-tree evidence, rather than predicted in this commit.
