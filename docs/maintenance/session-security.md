# Session Security Operations

## Scope and Compatibility

This release invalidates cached authentication when account credentials, account state, role membership, or authorization policy changes. It keeps the existing login API, JWT format, token header, and frontend login/logout routes. Existing cached sessions do not contain security snapshots and must sign in once after the upgrade. This change does not clear local drafts or introduce a database migration.

A targeted account change invalidates every session for that account. Other accounts remain signed in. Role definition, role status, role data scope, menu permission, and user-import changes invalidate all accounts. A batch with more than 256 user IDs also uses the global policy fence. A transaction that accumulates more than 256 targeted fence keys acquires the global fence before further writes. Inform administrators that these operations require affected users to sign in again. A self-service password change succeeds and requires a new login on the next authenticated request.

Requests authenticated before a security mutation starts may finish. New session acceptance, refresh, and issuance are checked against the fences. Profile-only writes allow nickname, email, phone number, and sex, with an update timestamp; a delayed cached profile cannot restore an old password, status, department, or role.

Generated-media privacy, durable conversation deletion, and other commercial-launch requirements remain separate work.

## State and Atomicity

The persistent Redis keys are `security:fence:user:<userId>` and `security:fence:policy`. Values are opaque random epochs, not counters or timestamps:

```text
active a:<random> --owned begin--> pending p:<random>
pending p:<owner> --owned completion--> active a:<fresh-random>
```

Both snapshots are stored in `LoginUser`. Login captures the policy snapshot before account lookup, then the user snapshot before the authoritative account and permission reads. Issuance atomically checks both active snapshots and requires a new session key. Refresh, including `setLoginUser`, atomically checks both snapshots and requires an existing session key. A late refresh cannot recreate a logged-out or expired session. A read first obtains the serialized session's identity and snapshots, then atomically reads the current session and compares the fences; it verifies the returned identity and snapshots before acceptance. A normal concurrent refresh of the same session remains valid.

Mutation guards sit directly inside the concrete user, role, and menu service methods. Public helpers and internal calls use the same guard, so self-invocation does not bypass it. Nested scopes reuse their owned context. For actual Spring transactions, the fence remains pending until transaction completion. A confirmed commit or rollback rotates to a fresh epoch. An unknown outcome leaves the fence pending. An active transaction without completion synchronization is rejected before persistence. A synchronization-only context does not establish a database transaction and follows the nontransactional rules.

Every scope acknowledges normal completion with `markSuccessful()` only after its final intended persistence write returns. Nontransactional scopes rotate only when the outermost owned scope closes and every nested scope has acknowledged completion. An exceptional or unacknowledged nested scope keeps all owned fences pending, even if its caller catches the exception and acknowledges its own scope. Thread-local ownership is released on close; an independent later operation cannot accidentally adopt the uncertain scope. Actual transactions use their confirmed completion callback regardless of scope acknowledgments.

User imports preserve partial-success behavior. Empty input is rejected before opening the global fence. Ordinary validation, permission, and duplicate-row reports are produced after the safely completed outer scope closes. Each actual row mutation has its own nested scope: a caught mapper exception keeps the global fence pending even when later rows succeed. A normal import report alone does not leave authentication indefinitely pending.

Each Lua operation compares all relevant values atomically. Another owner cannot acquire an already pending key or finish its mutation. Completion never restores a previous epoch. The authentication path does not read the database or scan session keys. Reads use one initial session `GET` and one bounded Lua read; issuance and refresh use one bounded Lua write. Mutation completion uses at most 257 fence keys, including a global fallback after 256 targeted keys. Session payloads use the configured production Redis serializer; fence values and script arguments are raw UTF-8 strings.

## Redis Deployment Requirements

Use standalone Redis with multi-key Lua support. These scripts are not Redis Cluster compatible because session, user, and global keys do not share a hash slot. Do not deploy this implementation unchanged to a sharded Redis Cluster.

Fence keys have no expiry. Provision Redis durability and a no-eviction policy for the security state, and monitor availability and storage capacity. An unavailable Redis, a missing snapshot, a missing current fence, or a mismatch denies authentication. Losing a fence does not make an old session acceptable. Do not manually delete, expire, or restore fence keys as a way to unlock an account.

After restoring Redis from a backup, keep application writes quiesced and force a fresh global policy epoch before accepting traffic. A backup may contain both old sessions and old fence values; reopening without global rotation could restore obsolete authentication. Confirm the database restore/outcome separately.

## Failure Behavior and Diagnostics

| Failure | Result | Operator action |
| --- | --- | --- |
| Redis begin fails or another owner is pending | The protected mapper mutation is not reached | Restore Redis availability or resolve the existing pending operation; retry deliberately |
| Database commit or rollback is confirmed and owned completion succeeds | A fresh epoch invalidates old snapshots | Users sign in again |
| Database finishes but Redis completion fails | Owned pending values remain denied | Confirm the database outcome and perform controlled recovery |
| Nontransactional persistence throws or a nested write lacks acknowledgment | All owned pending values remain denied, including caught import write failures | Establish the database outcome before controlled recovery |
| Transaction outcome is unknown or the process stops while pending | Pending values remain denied indefinitely | Confirm the outcome before recovery |
| Session is deleted or expires before refresh | Refresh is rejected and the session stays absent | Sign in again |

Completion diagnostics report only the failure category and fence count. They do not contain tokens, passwords, session payloads, or ownership secrets. The messages `Security fence completion failed`, `Security mutation transaction outcome is unknown`, and `Security mutation autocommit outcome is unconfirmed` require investigation; they are not automatically cleared by a timeout. Spring may also record an after-completion failure after a committed transaction. A successful database commit does not establish that Redis completion succeeded.

## Controlled Pending-State Recovery

There is no unauthenticated HTTP recovery endpoint and no automatic expiry-based reopening. Recovery is an authenticated operator procedure, performed with conflicting application writes stopped:

1. Quiesce the relevant account mutations, or all security writes for a global/uncertain operation. Preserve the incident timeline and inspect the database transaction outcome. If the outcome cannot be established, keep the fence pending.
2. Inspect only the relevant fence keys through authenticated Redis administration. Obtain their exact current pending values. Do not inspect or export session payloads, and do not enumerate all token keys. For a process-wide incident, identify all affected pending fence keys before reopening traffic.
3. Generate a new unpredictable active value for each recovery operation. It must start with `a:` and must never reuse a previous epoch.
4. Atomically compare every affected key with its exact pending ownership value and replace it with the fresh active value only if every comparison matches. If any key changed, stop and investigate rather than overwriting another operation. The following single-owner Lua shape illustrates the required comparison; pass all affected keys as `KEYS`, the exact owned pending value as `ARGV[1]`, and the fresh active value as `ARGV[2]`:

   ```lua
   for _, key in ipairs(KEYS) do
       if redis.call('GET', key) ~= ARGV[1] then
           return 0
       end
   end
   for _, key in ipairs(KEYS) do
       redis.call('SET', key, ARGV[2])
   end
   return 1
   ```

5. Verify the fresh values are persistent, verify old sessions are rejected, and complete a fresh login against the confirmed database state before resuming writes. Record the operation without tokens, passwords, payloads, or pending ownership values in public logs.

Never recover by restoring an old active epoch, deleting a pending key, accepting an unverified transaction outcome, or running an unconditional `SET` over a pending value. When multiple owners are involved, recover each confirmed owner group separately while writes remain quiesced.

## Validation

`TokenSessionRedisIntegrationTest` uses disposable real Redis and the production serializer for snapshot validation, logout/expiry races, pending ownership, completion failure, rollback/unknown outcomes, nested acknowledgment, thread-context release, bounded global fallback, and concurrent refresh. `LoginSnapshotRedisIntegrationTest` controls mutation barriers during account and permission reads. `SecurityMutationBoundaryRedisIntegrationTest` invokes the actual service entry points and Spring transaction proxies, checking pending state before every observable mapper write, preventing writes when begin fails, retaining denial after uncertain nontransactional failures, and separating ordinary partial-import reports from caught mapper failures. It also exercises synchronization-only completion. `ProfileSecurityMysqlIntegrationTest` executes the production MyBatis profile XML against an isolated disposable MySQL database.

These infrastructure tests are enabled by their documented `SESSION_TEST_REDIS_*` and `SESSION_TEST_MYSQL_*` environment variables in the test sources. Without a configured disposable service they skip explicitly; a skipped run is not infrastructure acceptance. Never point them at a production database or Redis instance.
