# Workspace Conflict Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Prevent silent multi-device workspace loss and provide a recoverable Chinese conflict workflow.

**Architecture:** Opaque content revisions and atomic indexed conditional updates protect persisted metadata. The Vue store pauses conflicting saves, retains scoped drafts and exposes explicit conditional recovery in the existing AppShell dialog style.

**Tech Stack:** Java 17, MyBatis/MySQL, Vue 3, existing Node test runner and browser validation.

**Spec:** `docs/superpowers/specs/2026-12-03-workspace-conflicts.md`

## Global Constraints

- Keep the existing Vue 3 store and /edu/workspace GET/PUT endpoints.
- Do not migrate an existing database, rewrite Git history, or publish private data. Reuse the existing indexed user_id and LONGTEXT workspace_json.
- Keep UI copy in edu-ai-vue3/src/locales/zh-CN.json with English keys. Keep source comments, public documentation and commits in English. Preserve custom multilingual names and historical default-project identity.
- Never overwrite a newer remote snapshot automatically, including initial bootstrap, retry, nickname rollback, queued saves, or reauthentication recovery.
- Keep current account/token context checks and the existing protection against partial/failed remote bootstrap.

### Task 1: Revision Protocol and Recoverable Conflict Workflow

**Files:**
- Modify: `ruoyi-system/src/main/java/com/ruoyi/system/ai/service/UserWorkspaceService.java`
- Modify: `ruoyi-system/src/main/java/com/ruoyi/system/mapper/EduUserWorkspaceMapper.java`
- Modify: `ruoyi-system/src/main/resources/mapper/system/EduUserWorkspaceMapper.xml`
- Modify: `ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/EduWorkspaceController.java`
- Modify: `ruoyi-framework/src/main/java/com/ruoyi/framework/web/exception/GlobalExceptionHandler.java` for workspace-only HTTP status mapping
- Modify: `edu-ai-vue3/src/stores/workspace.js`, `src/services/http.js`, `src/components/AppShell.vue`, `src/locales/zh-CN.json`
- Modify: `edu-ai-vue3/src/views/WorkspaceTransferView.vue` only for revision-aware staged import and reviewed feedback
- Modify: `scripts/ci/english-compatibility.json` only for the two existing nickname test entries whose call syntax changes to the revision-aware helper; preserve their escaped compatibility literals exactly
- Test: workspace service/controller/mapper tests in existing Java test modules and `edu-ai-vue3/tests/workspace.test.js`; focused HTTP error and exception-handler tests asserting both wire status and JSON code
- Create: `docs/maintenance/workspace-conflicts.md`

**Interfaces:**
- Consumes: existing getWorkspace/saveWorkspace API and scoped local cache.
- Produces: GET data.revision, PUT request revision and success data.revision; matching HTTP/application code 428 for a missing precondition, 400 for malformed syntax, and 409 for a stale precondition; safe typed client errors containing only numeric code/status and sanitized text; store conflict state and explicit resolution/recovery actions consumed by AppShell.

- [x] **Step 1: Write failing backend and store behavior tests.** Reuse the current VM store harness and actual Vue reactivity; update fake API responses to the real new contract. Record baseline failures for the following transitions:

```text
read A,B at r0; save A(r0,A1) -> r1; save B(r0,B1) -> HTTP/code 409; DB still A1
queue local X,Y; X -> r1; Y must send r1
queue local X,Y; X -> 409; Y never writes; local draft still Y
restart with pending draft(base=r0), remote=r1 -> conflict, no PUT
restart with pending draft(no base), remote=r1 -> review, no PUT
edit during initial GET, remote=r1 -> review, no automatic revision assignment
save stale r0 with payload equal to current r1 -> HTTP/code 409
missing revision -> HTTP/code 428
malformed/unsupported revision syntax -> HTTP/code 400
error object exposes safe numeric fields and sanitized text, never body or credentials
reject malformed authored entries before legacy normalization can drop/deduplicate them
review remote=r1; remote advances=r2; keepLocal(r1) -> conflict, not overwrite r2
loadRemote -> old local draft recoverable; switch account -> old responses ignored
restoreRecovery(original base=r0) -> review; late old callbacks cannot replace resolved state
valid workspace import -> staged account-scoped draft with original base/origin, explicit review, no automatic PUT
malformed import -> current draft unchanged
```

- [x] **Step 2: Implement bounded revision-aware persistence.** Hash exact stored UTF-8 JSON, validate the submitted DTO before any normalizer can drop authored fields, measure the final serialized payload as UTF-8 bytes, enforce the spec's combined reference count, and atomically compare the previously read raw JSON or lock the row across comparison/update. Use binary comparison to avoid server-default collation surprises. Do not truncate old reads or persist revision into workspace_json. Distinguish duplicate-key creation conflicts from infrastructure errors. Map only workspace precondition/conflict errors to actual HTTP 428/409 with matching JSON code; preserve existing status behavior for unrelated exception types.

```sql
update edu_user_workspace
set workspace_json = #{workspaceJson}, update_time = sysdate()
where user_id = #{userId}
  and cast(workspace_json as binary) = cast(#{expectedJson} as binary)
```

- [x] **Step 3: Implement the conflict state and accessible recovery UI.** Preserve safe numeric error fields in a typed client error; keep scoped baseRevision and recovery copies. Gate all bootstrap persistence until legacy/malformed/missing-base drafts and initial-GET edits are classified for review. Add explicit review/load/keep actions, conditional resave, fresh-conflict handling, keyboard/focus behavior and Chinese catalog copy. Keep project names as text; never render untrusted HTML. Use existing dialogs and restrained layout.

- [x] **Step 4: Verify integration and interaction.** Run focused Java tests, disposable MySQL CAS/creation-race/HTTP status tests (400 malformed, 428 missing, 409 stale), all student Node tests, student production build, release-content checks, and git diff --check. Root will provide real-browser screenshots/keyboard testing after implementation; name the tested locators and conflict fixture needs in the report. Include failed resolution, offline retry, account-switch and no-auto-PUT bootstrap cases.
- [x] **Step 5: Document and commit.** Explain lockstep frontend/backend release, 428 behavior for old clients, local recovery privacy and limits. Commit only this task's named files and its spec/plan; write a report with red/green evidence, exact protocol, tests, known limitations and self-review.

Implementation validation: clean reactor verification passed with all 291 Java tests active, including disposable MySQL/Redis integration. After two independent review fix rounds, all 63 student Node tests and the student production build passed. Root verified 46 workspace and 38 authentication HTTP assertions against the packaged Java 17 application, desktop keyboard/focus behavior, 375px conflict/recovery layout, another-device update during review, explicit conditional resolution, no automatic upload on load/restore, controlled Chinese network errors, and a visible non-inert recovery warning under selective browser-storage failure. Independent scoped rereview approved spec compliance and quality at 8933d989. Combined branch regression and exact-head GitHub CI remain release gates.
