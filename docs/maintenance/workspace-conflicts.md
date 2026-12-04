# Workspace Conflict Recovery

## Deployment Contract

Release the student frontend and backend together. GET /edu/workspace returns an opaque data.revision. PUT must submit that revision and receives the next data.revision. An absent row uses v1:empty; existing rows use a v1-prefixed SHA-256 digest of their exact stored UTF-8 JSON. The revision is transport metadata and is not persisted inside workspace_json.

This release requires no database migration. It reuses the unique user_id index and LONGTEXT workspace_json column. Updates compare the previously read JSON with a binary SQL predicate so a case-insensitive database collation cannot permit a stale write. Simultaneous initial inserts rely on the existing unique key; the losing insert becomes a conflict.

Workspace errors carry matching actual HTTP status and JSON code:

| Status | Meaning | Client Response |
| --- | --- | --- |
| 400 | Invalid revision syntax or authored metadata | Preserve the draft and correct the invalid input. |
| 409 | A stale revision or a concurrent initial insert | Pause automatic saving and require explicit review. |
| 428 | Missing revision, including older clients | Load the updated frontend and review the draft before saving. |

Do not disable the precondition to accommodate cached older frontends. Use a coordinated release with cache revalidation for the HTML entry point; fingerprinted assets can keep their existing immutable policy. Rolling back only the backend or only the frontend breaks this protocol. A full rollback also removes the concurrent-write protection, so preserve pending device drafts before considering it.

## Validation And Ownership

Ownership comes from the authenticated user; request user identifiers are not accepted. New writes reject malformed authored entries before legacy read normalization, unknown fields, duplicate project IDs and per-project session references, invalid field types, control characters and exceeded limits. The limits are 256 projects, 5,000 session-name entries, 10,000 combined session memberships and name keys, 128 Unicode code points per ID, 200 per project/session name, 20 per assistant nickname, and 1 MiB of final serialized UTF-8 metadata. Existing stored rows are not bulk normalized or migrated.

The student client branches only on matching numeric status and code. Its workspace error retains controlled display text and numeric protocol fields, not response bodies or provider/server diagnostics. Ordinary network or malformed-protocol errors preserve drafts without pretending that synchronization succeeded.

## Review And Recovery

Pending drafts retain their original baseRevision, origin and reviewRequired classification in the existing account-scoped browser cache. Missing, malformed, stale or unknown bases require review. Edits made during initial loading also require review; a fresh GET must not silently authorize an older draft. Sessions can load while review is pending without reconciling away the draft's authored grouping.

The review dialog compares concise local and cloud summaries. Keeping this device submits a conditional write against the reviewed cloud revision. If the cloud changes again, the dialog requires a fresh comparison. Loading the cloud version first saves the replaced local metadata as the current account's recovery copy. Restoring that copy enters review with its original base and origin; it never uploads automatically.

Workspace-transfer imports use the same path. A valid import stages local metadata and requires review. It never sends exported cache fields directly to PUT or assigns a freshly fetched base to the imported draft. Malformed imports leave the current draft intact. Returning to chat uses client-side navigation so in-memory recovery remains available when browser storage is disabled.

Recovery is a single latest account-scoped copy on the current browser origin, not a durable backup service or a version history. A later replacement may replace it. Signing out removes the active account's workspace cache and recovery copy. Browser profile deletion, private browsing, storage quota failures and changing the site origin can remove or make copies inaccessible. When browser storage is unavailable, the UI explicitly asks the user to keep the page open; closing or refreshing can lose in-memory drafts. Workspace exports can contain personal project names and session aliases, so do not attach them to public issues, logs or commits.

## Acceptance

Run the workspace revision contract tests and the student Node suite. Use WorkspaceConflictMysqlIntegrationTest against an explicitly selected disposable loopback MySQL with WORKSPACE_TEST_MYSQL_PORT, WORKSPACE_TEST_MYSQL_USER and WORKSPACE_TEST_MYSQL_PASSWORD. The suite creates random temporary schemas, uses production mapper XML, proves exact-byte CAS under a case-insensitive collation, and forces concurrent creation/update reads to verify one winner and one conflict. Never point this fixture at a production database.

Real HTTP acceptance must separately assert both the wire status and JSON code for missing, malformed and stale revisions, unchanged stored data after a stale write, and authenticated ownership. A successful build or direct exception-handler invocation is insufficient HTTP proof.

Browser acceptance must cover opening review, Tab containment, Escape, focus restoration, disabled duplicate submission, live status/error announcements, recovery restoration, account changes, long project names, desktop layout and a 375px viewport. The modal uses the existing application shell and localized Chinese catalog. Do not interpret backend/store tests as browser acceptance.

### Recorded Acceptance: December 4, 2026

The task passed 291 Java tests across 25 suites with disposable MySQL/Redis and no skipped tests. This includes binary CAS and forced concurrent creation/update tests against real MySQL. After independent review fixes, all 63 student tests and the production build passed. The store suite covers account isolation, queued saves, missing/old draft bases, failed resolution, and import/recovery without automatic upload.

Root acceptance separately passed 46 workspace and 38 authentication assertions over real HTTP against the packaged application on Java 17. Actual browser checks covered desktop focus containment, inert background, Escape and focus restoration, long names and 375px action access, a second remote update during review returning 409, explicit conditional saving returning 200 with a confirming GET, and loading/restoring recovery without automatic PUT. Injected native request failures produced controlled Chinese feedback. A selective recovery-key quota failure followed by a successful active-cache write left one visible, live recovery warning below the header with mobile navigation closed.

The fixtures used only disposable synthetic accounts and isolated infrastructure. These results do not establish deployment readiness, provider availability, accessibility conformance for the entire application, or production capacity. Final combined regression and exact-head CI are separate release gates.
