# Recoverable Workspace Conflicts

## Goal

Two devices editing the same user's workspace must not silently overwrite each other. Preserve unsynced local project names, session grouping and assistant nickname, explain conflicts in Simplified Chinese, and let the user make an informed, recoverable choice. Do not redesign the navigation.

## Constraints

- Keep the existing Vue 3 store and /edu/workspace GET/PUT endpoints.
- Do not migrate an existing database, rewrite Git history, or publish private data. Reuse the existing indexed user_id and LONGTEXT workspace_json.
- Keep UI copy in edu-ai-vue3/src/locales/zh-CN.json with English keys. Keep source comments, public documentation and commits in English. Preserve custom multilingual names and historical default-project identity.
- Never overwrite a newer remote snapshot automatically, including initial bootstrap, retry, nickname rollback, queued saves, or reauthentication recovery.
- Keep current account/token context checks and the existing protection against partial/failed remote bootstrap.

## Protocol

GET adds an opaque revision to its existing data object. Use `v1:` followed by 64 lowercase hexadecimal SHA-256 characters for the exact stored UTF-8 JSON; an absent row uses `v1:empty`. Hashing occurs only on bounded workspace reads/writes, not per chat event. PUT includes revision alongside the existing workspace fields; success returns data.revision. Missing revision returns application code and actual HTTP status 428; malformed or unsupported revision syntax returns application code and actual HTTP status 400; stale well-formed revision or a racing first insert returns application code and actual HTTP status 409. Assert both wire status and JSON code in integration tests; a JSON code over HTTP 200 is not this contract. Add a workspace-specific exception response that does not change status behavior for unrelated legacy service errors. Include no current remote payload in error messages. Ownership always comes from SecurityUtils, never request user IDs.

Use an atomic SQL conditional update on indexed user_id and the exact previous raw JSON (binary comparison), or an equivalently proven row-locked transaction. A read-compare-unconditional-update is invalid. Handle unique-key races on first creation. A semantic no-op may return the matched current revision without a write. Never persist the revision as business metadata.

Always validate the request revision before considering a no-op. A stale revision still conflicts when its submitted payload happens to match current data.

Validate the original request before any legacy normalizer can drop blank/malformed projects, deduplicate IDs, or omit name entries. Bound new writes to at most 1 MiB of final serialized UTF-8 metadata bytes, 256 projects, 5,000 session-name entries, 10,000 combined references (one for each project membership in `projects[].sessionIds` and one for each `sessionNames` key), 128 Unicode code points per ID, 200 per project/session name, and the existing 20-code-point assistant nickname. Reject rather than silently truncate, deduplicate, normalize away, or remove authored input. Existing reads remain compatible and no stored data is bulk rewritten.

The student HTTP client exposes a typed workspace API error with only the numeric application code, actual HTTP status, and a sanitized display message. It must not retain or attach the parsed response body, credentials, or server details. Preserve this safe type through request wrappers. Conflict logic branches on numeric code/status, never translated message text; malformed or mismatched status/code is an ordinary save error and must keep the draft.

## Store and UI

Track the server revision separately from local mutation counters; persist the base revision with each pending local draft. Take the expected revision when a queued save executes so consecutive same-device writes chain correctly. If a conflict occurs, pause later saves and keep new local edits as a pending draft. A generic retry must not update the base revision and overwrite the remote document.

An absent, malformed or unknown draft base revision requires explicit review. This includes old v2 pending caches and local edits made during the initial remote GET. Bootstrap must gate every persistence/upload path until the draft is classified; `remoteReady` must never trigger a save for a pending legacy draft or an edit made during GET. Never assign a freshly fetched revision to an older unreviewed draft and upload it automatically. Preserve the draft even if review data cannot be fetched.

Offer an explicit conflict review in the existing application shell. Explain that another device changed the workspace, show a concise local/remote project summary using text rendering, and provide explicit choices to load the remote version or keep this device's version. Keep-this-device is an ordinary conditional save against the reviewed remote revision, never a force-write API. If the remote changes again, stay in conflict. Loading the remote version keeps an account-scoped recovery copy of the replaced draft and an accessible way to restore/review it. Switching accounts must never apply or display another user's snapshots. If localStorage is unavailable, show the existing keep-page-open warning and do not imply a durable backup.

Recovery copies retain their original base revision and origin. Restoring one enters the same review flow, never generic auto-sync with a newly assigned revision. Capture the latest local draft when resolving, including edits after the dialog opened. Ignore or invalidate older queued saves and late nickname rollback callbacks after an explicit resolution.

The existing workspace-transfer import is also a persistence caller. Stage a valid import as an account-scoped local draft with its original base revision and origin where present, then require the same explicit conflict review. Do not PUT imported cache fields directly or assign the current remote revision to an unreviewed imported snapshot. Malformed imports fail without replacing the current draft. Explain the review requirement through the reviewed Chinese catalog.

Use the existing modal/dialog and focus-management conventions. Test keyboard open, Tab containment, Escape, focus restoration, saving/error/conflict announcements, disabled duplicate submission, 375px viewport, long names and normal desktop layout. Preserve a recoverable draft on failed resolution.

## Acceptance

- A and B read r0; A writes r1; B writes r0 and gets both wire HTTP 409 and JSON code 409 with database r1 unchanged.
- Two simultaneous first writes cannot overwrite each other; one succeeds and the other conflicts.
- Missing revision returns both HTTP and JSON code 428; malformed/unsupported revision syntax returns both HTTP and JSON code 400; oversized/invalid fields and a request naming another user cannot bypass the contract. Workspace errors never include the remote workspace payload.
- Multiple queued local changes use the latest successful revision; a conflict stops the queue, retries and nickname rollback from overwriting remote data.
- Reopening with an old v2, malformed, missing-base, or stale pending draft detects review/conflict, preserves it, and performs no automatic PUT. Mutations during the initial GET also require review and must not acquire the fetched revision.
- Both explicit resolution choices are conditional and recoverable; another concurrent remote write still conflicts.
- Logout/account changes, slow responses and disabled browser storage preserve isolation.
- Real MySQL validates the conditional SQL behavior; store tests validate state transitions; real-browser interaction validates the actual dialog.
