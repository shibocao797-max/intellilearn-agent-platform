# Session Security Fences

## Scope

Invalidate cached authentication after account disable/delete, password changes, user-role changes, role status/permission/data-scope changes, and menu permission changes. Prevent concurrent refresh, profile-cache updates, or login from restoring authentication based on an obsolete security state. Keep the existing JWT header and login API. This is a security hardening release, not a production deployment or an existing-database migration.

## Binding Constraints

- Use Java 17 and the existing Spring/Redis stack; do not introduce a second token protocol or a database migration.
- Preserve unrelated local changes. Never stage private documents, real user data, uploads, database exports, logs, secrets, or generated build output.
- Default application UI to Simplified Chinese. Keep public documentation, source comments, commit messages, and PR text in English. Authored Chinese strings belong only in the two reviewed locale JSON resources.
- Do not rewrite Git history or migrate an existing database.
- Security checks must not enumerate all sessions, use Redis KEYS, or perform a database read on every authenticated request.
- Redis failures and missing/mismatched security snapshots fail closed. Do not log tokens, passwords, or session payloads.

## Mechanism

Use durable Redis security fences: a random per-user epoch and a global authorization-policy epoch. A LoginUser stores both snapshots. Old cached sessions without snapshots require a new login. Authenticated reads validate both snapshots. New login captures the policy epoch before reading account/permissions, captures the user epoch before the authoritative account read, and atomically compares both again when caching the newly issued session.

Existing-session refresh and setLoginUser atomically compare both fences and require the session key still to exist. A deleted, expired, or revoked session cannot be recreated by a late refresh. Remove the full-token scan in refreshPermissionByRoleId.

Security-sensitive mutations establish an owned pending fence before changing the database. Failure to establish it prevents the mutation. A pending fence denies both new issuance and existing sessions. After transaction completion, compare-and-set the owned pending value to a fresh active epoch; rollback may also rotate to a fresh active epoch. Never restore an old epoch. A completion failure leaves the pending value in place and is observable; do not use a timeout that silently restores access. Concurrent mutation ownership must not permit one transaction to clear another transaction's pending state.

Prefer targeted user fences for known affected users. Policy changes rotate the global fence, requiring all accounts to sign in again. Large or import-based security mutations may use the global fence with that behavior documented. Existing in-flight requests authenticated before a mutation may finish; new authentication and refresh must be fenced. Cross-service/self-invocation entry points must not bypass the mutation boundary.

Profile-only writes must allowlist profile fields. A cached SysUser submitted by an already authenticated profile request must never write an obsolete password, status, department or role back through a generic user mapper after an administrator's security change. Preserve nickname/email/phone/sex updates through a dedicated mapper boundary.

## Recovery and Compatibility

Document the one-time logout on upgrade, global reauthentication after policy changes, persistent pending-state recovery after a process/Redis failure, and the standalone Redis assumption of multi-key atomic scripts. Recovery must create fresh active epochs after confirming database outcome and quiescing conflicting writes. Never provide an unauthenticated HTTP recovery endpoint. A failed Redis preflight must not commit the protected database mutation.

No claim is made that all commercial-launch blockers are resolved. Generated media privacy and durable conversation deletion remain separately tracked.

The administrator self-password form must prevent duplicate submission while saving. On confirmed success, clear password inputs, show a localized reauthentication message, clear local authentication and navigate to login without depending on a second network request. On failure, retain a correctable form and release its busy state without exposing passwords. This must not clear account-scoped workspace drafts.

## Acceptance

1. Two sessions for the same user fail after user revocation; another user's session remains valid for a targeted change.
2. Global policy revocation rejects all old snapshots without scanning token keys.
3. A barrier-controlled refresh after logout, expiration, or revocation cannot restore the key.
4. Login overlapping disable/password/role changes cannot issue a usable stale session.
5. Pending fences deny reads, refresh, and issuance. Concurrent mutation ownership and rollback do not restore an obsolete snapshot.
6. Redis failures before mutation prevent database writes; failure after commit keeps access denied and is surfaced in diagnostics.
7. User, role, menu, import, batch membership, and self-password entry points are covered by actual mutation tests.
8. Real Redis integration exercises the production Lua serialization and expiration behavior. Unit tests cover deterministic transaction ordering and failures.
9. Both existing frontend login/logout flows remain compatible; local cached drafts are not erased on reauthentication.
10. A delayed profile update after an administrator disables the account, changes its department or resets its password cannot restore cached security fields.
11. Self-password success explicitly returns the administrator to login; failed requests remain recoverable and concurrent submissions issue only one mutation.
