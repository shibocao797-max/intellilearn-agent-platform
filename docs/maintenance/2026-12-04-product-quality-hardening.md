# Product Quality Hardening Acceptance

Review date: December 4, 2026. This record supplements the historical
[commercial-readiness review](2026-12-03-commercial-readiness.md). It records
bounded engineering acceptance, not commercial-launch approval.

## Account and Authorization Boundaries

- User, credential, role, and permission mutations fence session creation and
  refresh through Redis epochs. An existing token must not survive a confirmed
  security change or be recreated by a late refresh after logout.
- Transaction outcome controls invalidation. An unknown outcome remains closed
  pending operator recovery; there is no timeout that silently opens access.
- Autocommit writes require explicit normal-completion acknowledgment from all
  nested scopes. A caught mapper failure remains pending; synchronization-only
  contexts cannot report an actual database commit. Routine import validation
  reports preserve partial success without leaving global authentication pending.
- Case-insensitive login revalidation uses the stable user ID while rejecting a
  real rename race. Cached profile edits cannot restore stale credentials or
  permission fields.
- The mutation scripts support standalone Redis. Redis Cluster support is not
  established, and pre-upgrade sessions require a fresh sign-in.
- See [session-security maintenance](session-security.md) for recovery and
  operational constraints.

## Recoverable Workspace Conflicts

- Server-issued revisions and conditional writes prevent a stale device from
  silently replacing a newer workspace. Preconditions are checked before no-op
  handling, and the database write uses an atomic raw-JSON comparison.
- A conflict pauses the write queue and preserves the original local draft.
  Loading the cloud version does not silently upload that draft; restoring its
  recovery copy opens an explicit review. A second remote change requires
  another review rather than overwriting the new version.
- Recovery-copy durability is independent of active-cache success. Failed
  recovery storage keeps a visible warning, including on narrow screens with
  navigation closed. This is a warning, not a promise that a failed browser
  storage write preserved the draft across a reload.
- Network failures use controlled localized feedback. Review dialogs contain
  keyboard focus, close with Escape, and return focus to their trigger.
- See [workspace-conflict maintenance](workspace-conflicts.md) for revision,
  validation, and recovery semantics.

## Bounded Retrieval Refresh

- One builder constructs and atomically publishes complete immutable snapshots.
  Concurrent cold searches can fall back immediately; searches with an existing
  usable snapshot do not wait for document rebuilding. Query embedding remains
  synchronous.
- Exact title, subject, tags, and chunk-text input controls vector reuse; stored
  hashes are not trusted. Metadata changes independently, and removed or
  disabled entries leave the next successful snapshot.
- Candidate selection defaults to 80 and accepts only 1 through 512. A failed
  refresh retains the old complete snapshot only within the 600000-millisecond
  monotonic age budget; the exact deadline falls back. Scheduled refresh can
  recover after an initial failure.
- Real indexing logic with a counting model-boundary double measured 80 initial
  document embeddings, zero for an unchanged refresh, and one for a one-document
  change. This is avoided work, not a measured latency or capacity guarantee.
- Independent task review approved spec compliance and code quality. The
  focused 41-test run and final 352-test backend run had no failures,
  errors, or skips. Host tests used JDK 21 targeting Java 17; full exact-head
  Java 17 CI remains a separate publication gate. See
  [retrieval-refresh maintenance](retrieval-refresh.md).

## Verified Account and Workspace Checkpoint

- The combined backend checkpoint before retrieval changes passed 291 tests
  across 25 suites with no failures, errors, or skips. Real disposable MySQL
  cases exercised competing inserts and updates, binary comparison behavior,
  and security-profile persistence.
- Actual HTTP acceptance against the packaged application in a Java 17
  container passed 38 account/security assertions and 46 workspace assertions.
  Wire and application statuses were checked together, including 400, 428, and
  409 rejection paths, unchanged persistence on rejection, and account
  isolation. The full 84-assertion run passed again against the combined backend
  package after retrieval commit `dd71df1`, using Temurin 17.0.20.1. Only
  run-owned synthetic users and infrastructure were used; no provider was
  called, and vector retrieval was disabled only in that runtime fixture.
  After the final autocommit-outcome fix, all 84 assertions passed again against
  the fresh package in the same Java 17 fixture.
- The final student source passed 63 tests and its production build; the final
  administrator source passed 25 tests and its production build. The
  administrator build retains existing bundle-size and Browserslist warnings.
- Real-browser workspace acceptance covered desktop keyboard navigation,
  Escape/focus return, 375-pixel layout, two-device conflicts, a second change
  during review, recovery across reload, deliberate conditional save, native
  network failures, and selective recovery-storage failure. These checks do
  not establish application-wide accessibility conformance.

## Final Combined Local Acceptance

- After all four tasks and the independently reviewed autocommit-outcome fix,
  a fresh `mvn clean verify` passed 352
  tests across 26 suites with zero failures, errors, or skips. All required
  Redis/MySQL environment flags pointed to run-owned disposable services.
- The infrastructure checker ran immediately after that clean reactor build.
  All six exact required reports passed: conversation Redis 3 tests, login
  snapshot Redis 6, token-session Redis 15, mutation-boundary Redis 83, profile
  MySQL 1, and workspace MySQL 2. No stale replacement report or skipped suite
  satisfied the gate.
- Final whole-branch review identified an autocommit failure path that reopened
  security fences before the outcome was known. Regression tests reproduced
  the failure across 25 real service entry points and a synchronization-only
  context. The correction also covers nested failures and ordinary partial-import
  reports. Independent rereview approved the complete nine-file fix with no
  remaining findings; its focused run passed 105 tests without failures or skips.
- CI now provisions separate disposable MySQL and Redis services and runs the
  report gate immediately after Maven. The SQL-initialization validation keeps
  its separate container and lifecycle. See the
  [infrastructure-test-gate guide](infrastructure-test-gates.md).
- Host reactor verification used JDK 21 targeting Java 17. Actual HTTP runtime
  acceptance used Java 17 as recorded above; the complete Java 17 test/build
  matrix belongs to exact-head GitHub CI.

Publication also requires independent whole-branch review, final staged-content
checks, and every CI check passing for the exact pull-request head. GitHub is
the authoritative record of the resulting CI and merge state. A source merge
does not deploy a service or approve the commercial launch.

## Commercial-Launch Blockers and Limits

1. Generated local and MinIO media can still have direct anonymous URLs.
   Metadata ownership checks do not protect these byte-serving paths. A
   complete fix needs private canonical assets, owner-authorized preview and
   download, explicit expiring/revocable sharing, and rehearsal of old-link
   handling for both adapters. New private writes alone do not revoke old
   public URLs.
2. Conversation deletion versus running-task completion still needs explicit
   cancellation, tombstone, retention, and retry semantics with concurrency
   acceptance proving erased conversations cannot reappear.
3. The planned China/all-age service has no verified deployment region, domain,
   enabled-provider availability, operator/privacy contacts, retention design,
   or age/guardian process. This change does not establish regulatory or
   provider-policy suitability.
4. AI-answer quality, retrieval provenance quality, quotas, cancellation cost,
   and real operating capacity remain separate gates. Fewer embedding calls
   do not establish response latency or capacity for 1,000 users.
5. Dependency audits still contain unresolved advisories, and broader generated
   HTML isolation and browser regression coverage require further work. A
   successful build is not a clean dependency-security assessment.

No production deployment, existing-database migration, history rewrite, or
upload of local learner data is part of this acceptance.
