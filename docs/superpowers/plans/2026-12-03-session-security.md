# Session Security Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Make cached authentication obey account and permission changes without session scans or refresh resurrection.

**Architecture:** Random Redis user/policy epochs bind each LoginUser to the security state used at authentication. Owned pending fences surround protected database mutations; atomic issuance/refresh scripts reject stale snapshots.

**Tech Stack:** Java 17, Spring Boot 4.0.3, Spring transactions/AOP, existing Redis serialization, JUnit and disposable Redis integration.

**Spec:** `docs/superpowers/specs/2026-12-03-session-security.md`

## Global Constraints

- Use Java 17 and the existing Spring/Redis stack; do not introduce a second token protocol or a database migration.
- Preserve unrelated local changes. Never stage private documents, real user data, uploads, database exports, logs, secrets, or generated build output.
- Default application UI to Simplified Chinese. Keep public documentation, source comments, commit messages, and PR text in English. Authored Chinese strings belong only in the two reviewed locale JSON resources.
- Do not rewrite Git history or migrate an existing database.
- Security checks must not enumerate all sessions, use Redis KEYS, or perform a database read on every authenticated request.
- Redis failures and missing/mismatched security snapshots fail closed. Do not log tokens, passwords, or session payloads.

### Task 1: Fence Authentication and Security Mutations

**Files:**
- Modify: `ruoyi-common/src/main/java/com/ruoyi/common/core/domain/model/LoginUser.java`
- Create: focused session-fence collaborator(s) in the existing common/framework security packages
- Modify: `ruoyi-framework/src/main/java/com/ruoyi/framework/web/service/TokenService.java`
- Modify: `ruoyi-framework/src/main/java/com/ruoyi/framework/web/service/UserDetailsServiceImpl.java`
- Modify: `ruoyi-framework/src/main/java/com/ruoyi/framework/security/filter/JwtAuthenticationTokenFilter.java` if needed to propagate failed verification
- Modify: the security mutation boundaries in `ruoyi-system/src/main/java/com/ruoyi/system/service/impl/SysUserServiceImpl.java`, `SysRoleServiceImpl.java`, and `SysMenuServiceImpl.java`, or a focused framework aspect covering their actual public entry points
- Modify: `ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/SysRoleController.java` to remove the obsolete scan-based permission refresh
- Modify: `ruoyi-system/src/main/java/com/ruoyi/system/mapper/SysUserMapper.java` and `ruoyi-system/src/main/resources/mapper/system/SysUserMapper.xml` to allowlist profile-only writes instead of submitting cached security fields to generic updates
- Test: focused security-fence, token concurrency, mutation-boundary and Redis integration tests under the existing modules' `src/test/java`
- Create: `docs/maintenance/session-security.md`
- Modify: `ruoyi-ui/src/views/system/user/profile/resetPwd.vue` and focused administrator behavior tests for self-password reauthentication
- Modify: both reviewed `src/locales/zh-CN.json` catalogs and their tests for localized security feedback

**Interfaces:**
- Consumes: existing LoginUser serialization, RedisCache, transaction boundaries and user/role/menu service APIs.
- Produces: LoginUser user/policy security snapshots; bounded fence reads; atomic new-session issuance and existing-session refresh; owned mutation fences. Existing public login API and JWT header remain unchanged.

- [ ] **Step 1: Trace mutation boundaries and record the concrete hook map in the report.** Enumerate disable/delete/reset/update user, self-password, user-role grants, batch grants, role permissions/status/data scope, menu permission changes, and import. Include internal/self calls. Choose a focused collaborator rather than a circular dependency between framework and system.
- [ ] **Step 2: Write the failing behavior tests and observe their failures against the existing implementation.** Use literal epochs and barriers, not sleeps. At minimum exercise these sequences:

```text
issue A1,A2,B1 -> beginUserMutation(A) -> read/refresh A1 denied, B1 allowed
read A1 -> logout(A1) -> refresh(readCopy) -> key remains absent
captureLoginSnapshot -> begin+commitMutation -> issue(captured) denied
beginMutation(owner1) -> beginMutation(owner2) rejected -> finish(owner2) cannot clear owner1
Redis begin throws -> protected mapper mutation is never reached
DB commit succeeds -> Redis finish throws -> pending still denies authentication
```

Run focused Maven tests with `-pl ruoyi-framework -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=<focused test names>`; record actual failures. Use real disposable Redis for Lua/serializer integration; an in-memory fake alone is insufficient.
- [ ] **Step 3: Implement the spec's state machine.** Keep fence keys persistent and values opaque. Bind snapshots before the authoritative account/permission reads. Use atomic comparison for writes and reads whose races affect acceptance; never perform a compare followed by unconditional SET. Existing refresh requires an existing session. Protect security mutation completion with owner comparison and transaction outcome. Make failure diagnostic without secrets and provide explicit operational recovery documentation.
- [ ] **Step 3a: Close stale profile writeback.** Add a dedicated mapper for nickname/email/phone/sex updates. Test that a cached profile saved after an administrative disable, department change or password reset cannot restore the obsolete password/status/department.

```text
active(e1) --owned begin--> pending(owner) --owned completion--> active(e2)
pending(owner) --wrong owner / failure--> pending(owner)
refresh(session,e1,p1): accept only session exists AND user=e1 AND policy=p1
issue(new,e1,p1): accept only user=e1 AND policy=p1 AND both active
```

- [ ] **Step 3b: Complete self-password reauthentication UX.** Add submission state and duplicate protection. On success clear password inputs, show reviewed Chinese reauthentication feedback, locally clear authentication and navigate to login without relying on a network logout. Failed saves remain correctable and release submission state. Preserve workspace drafts and test success, duplicate submission and failure behavior.
- [ ] **Step 4: Verify all affected boundaries.** Run focused tests, full `mvn --batch-mode verify`, the release-content checker, and `git diff --check`. Include transaction commit/rollback and failure tests; inspect the actual serialized LoginUser in the real Redis integration test. Record test counts and any environment skips honestly.
- [ ] **Step 5: Self-review and commit the bounded deliverable.** Use an English commit message and stage only explicitly named source, tests and documentation. Write the report with changed paths, the concrete hook map, red/green commands, test results, failure/recovery semantics, compatibility effects, and any remaining concern.
