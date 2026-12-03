# Commercial Readiness Review

Review date: December 3, 2026. This is an engineering release record and acceptance specification, not a certification of commercial or legal readiness.

## Confirmed Product Decisions

- Give student and administrator journeys equal acceptance priority.
- Target users in China, including minors; the planned operator is an individual.
- Default software interfaces to Simplified Chinese. Keep GitHub presentation, documentation, source comments, seed content, commits, and pull requests in English. Keep Chinese UI text in reviewed locale JSON resources.
- Treat OpenAI, xAI/Grok, Google Gemini, and additional configurable providers as proposed integrations. Naming a provider does not establish availability, a data-processing agreement, or suitability for this audience.
- Benchmark clear task feedback, recoverable failures, organized conversations, accessible controls, and usable account settings. Do not copy competitors' branding or claim equivalent reliability.

## Release Scope

This release addresses a bounded set of reproducible failures. Each change must pass its regression tests and an independent code review before publication.

| Area | Previous failure | Required outcome | Evidence gate |
| --- | --- | --- | --- |
| Student workspace | Failed initial reads or retries could overwrite pending edits; late responses could affect a different account | Preserve pending drafts, show honest synchronization state, retry deliberately, isolate account lifetimes | Workspace read/write failure and logout/account-switch regression tests |
| Student navigation | Project/session actions depended on a context gesture | Visible action controls, keyboard-operable menus and dialogs, focus containment and restoration | Browser keyboard and mobile acceptance |
| Chat composer | Input-method Enter could submit an unfinished Chinese composition | Composition and modifier keys preserve editing; plain Enter submits once | Composer regression tests and browser input acceptance |
| Mobile empty chat | Empty-state actions and suggested questions visibly overlapped | Content occupies intrinsic space and scrolls above a stable composer | Current screenshots and DOM geometry at narrow/short viewports |
| Admin privacy | Duplicate-submit cache persisted mutation bodies; password reset feedback echoed a password | Keep only short-lived in-memory duplicate comparison, remove legacy cache, mask input and use neutral success text | Request/privacy regression tests |
| Media ownership | Video polling could use an unbound job ID | Validate owner, video type, and stored job binding before provider access; qualify mutation by owner/type | Controller regression tests |
| Generated HTML | Direct responses lacked explicit containment headers | Sandbox direct responses and disable caching/referrer disclosure | Response-header tests; preview containment remains a separate gate |
| Public AI errors | Provider/transport exceptions could enter client-facing task, graph, SSE, or ASR errors | Return fixed public messages without provider response bodies; preserve cancellation and valid output behavior | Adversarial sentinel regression tests |
| Ordinary request deadlines | A stalled fetch or response body could leave a non-streaming operation waiting indefinitely | Default 30-second deadline across JSON, text and binary consumption, explicit override up to five minutes, distinct timeout/cancellation failures, no automatic mutation retry | Deadline and actual HTTP-helper regression tests |
| Localization | Interfaces remained English after the product language decision changed | Chinese interface resources with English engineering artifacts and unchanged API identifiers | Locale tests, content checker, both builds, rendered core journeys |
| AI output language | Several specialist prompts forced English even for Chinese learners | Default learner-facing generated prose to Simplified Chinese, respect an explicit language request, preserve structured keys and programming syntax | Actual quiz/mind-map/code prompt regression tests; live model quality remains environment-dependent |

## Prelaunch Work That This Release Does Not Complete

| Priority | Risk and current boundary | Required implementation and acceptance |
| --- | --- | --- |
| P0 | Generated media can still have direct public local/MinIO URLs. Metadata ownership checks alone do not protect these URLs. | Private storage and owner-authorized download by default; explicit expiring sharing; old URL handling and disposable migration tests for both storage modes. |
| P0 | Deleting a conversation while a task runs can leave task payload/events and allow completion to recreate the session. | Define deletion, cancellation, tombstones, retention and retry semantics; prove completion cannot resurrect erased sessions under concurrent tests. |
| P0 | Cached login sessions may outlive account disable/delete or security changes. | Revoke relevant Redis sessions on account and credential/permission changes; test existing-token rejection and ordinary login behavior. |
| P0 | China, all-age operation and configurable foreign providers do not yet have a verified operational/privacy design. | Establish operator/contact details, actual enabled providers and processing locations, data categories, retention, deletion, age/guardian flows, AI disclosure, provider availability/terms, and qualified legal review before opening paid service. |
| P1 | Direct HTML headers do not contain every Blob/srcdoc preview or prevent all generated-script navigation. | Define an isolated rendering origin and capability policy; test hostile HTML, parent access, outbound navigation and download behavior. |
| P1 | Streaming connections and provider work have different cancellation/deadline needs from ordinary fetches. | Evaluate stream inactivity, provider cancellation and cost boundaries independently; ordinary 30-second fetch deadlines must not interrupt valid generation streams. |
| P1 | Quiz/modal keyboard behavior and browser regression coverage are incomplete. | Consistent Escape, focus containment/restoration and error announcements; committed keyboard, mobile and core-workflow browser tests. |
| P1 | Workspace synchronization does not resolve cross-device write conflicts. | Add server revisions/conditional writes with recoverable conflict UX and multi-client tests. |
| P1 | AI quality and operating cost are not bounded by this patch. | Curated RAG/provenance evaluations, provider/model quality budgets, per-user quotas, cancellation accounting and observable task latency/cost. |
| P1 | Historical diagnostics and media-status payloads can remain outside the new public-error boundary. | Review historical resultJson, resource/chat content, logs and media errors separately; define sanitization/retention without altering legitimate user content. |
| P1 | Locale resources and new LLM language defaults do not retroactively translate existing records or every fixed generated template. | Review fixed animation controls/teaching steps, fallback learning plans, legacy records and live provider output as separate content-localization acceptance; preserve technical syntax and user-authored content. |

P0 items are release blockers for the planned commercial launch. Priorities describe this product's engineering decisions; they are not legal conclusions.

## Data and Privacy Boundaries

The workspace can cache account-scoped conversation/project metadata in this browser. Successful synchronization does not mean there are no local copies. Signing out removes the current account's workspace cache and warns about pending changes; a failed server sign-out must retain the recoverable local state. Auth-token storage and every other application cache are not redesigned by this release.

Admin duplicate-submit comparison briefly holds request data in memory. This is not encryption. It no longer writes request bodies to the legacy session cache, and it removes that old cache key without clearing unrelated browser storage.

Provider-specific training, retention, regional availability, storage-location, and deletion promises must not be inferred from a provider's name. No operator identity, contact channel, retention duration, guardian consent, or compliance claim is invented in this release. Never send real learner records through synthetic acceptance fixtures.

## Validation and Publication Gates

1. Fetch the remote branch and inspect divergence; preserve unrelated local and private files.
2. Run targeted backend and frontend regressions for changed contracts.
3. Run Python content/manifest checks and build both frontends plus the backend.
4. Capture current student/admin core journeys, including mobile layout, keyboard menus/dialogs, failure recovery and Chinese text. Synthetic API fixtures validate presentation only; they do not prove real authentication, database persistence or model behavior.
5. Independently review final diffs, locale resources, file boundaries and staged content.
6. Publish an English pull request, wait for every CI check on its exact head, and merge only after all checks pass under the user's existing authorization. Do not deploy production or migrate an existing database as part of that merge.
7. Record actual evidence and unresolved limits. Stop temporary validation servers after acceptance.

## Current Verification Evidence

- Full Maven reactor verification passed after the final AI-language prompt changes: 205 tests, zero failures, zero errors, and zero skipped tests. The three Redis integration tests used a disposable Redis instance, which was removed after verification.
- The disposable MySQL initialization check passed fresh schema initialization, application-account privilege isolation, legacy-column upgrades, and repeated targeted upgrade execution. Its test container was removed; no existing database was migrated.
- The release-content checker regression suite passed all 15 tests, including the two exact locale-resource exceptions and continued rejection of duplicate locale keys, private paths, unexpected Chinese source text, malformed catalogs, and potential credential material.
- The student regression suite passed all 38 tests, including failed read/write recovery, account-lifetime isolation, IME handling, complete ordinary-request deadlines, raw task-status announcements, and preservation of custom projects whose names match the localized default label. The administrator suite passed all 20 tests, including request-body privacy, plain-text notices, click/keyboard account-menu behavior, and localized logout confirmation. Relative-time tests use a fixed clock and cover both an exact minute boundary and one millisecond beyond it.
- Both frontend production builds passed on the reviewed source. The administrator build retains existing asset/entrypoint size warnings and a stale Browserslist-data advisory; these are performance-maintenance work, not evidence of a failed build.
- Synthetic browser acceptance covered student project creation, renaming, cancel/delete, reload, name-dialog focus/Escape handling, logout/login, and data notices. The final custom-project reload retained a Chinese user-authored name. Narrow and short viewports included 390 by 700 and 320 by 568; the final 320-pixel document had no horizontal overflow and the composer remained usable.
- Administrator browser acceptance covered Chinese login/navigation, resource filters/pagination, opening the account menu with Enter or a click, moving focus with ArrowDown, closing with Escape and restoring focus, opening the profile, and confirming logout back to login. These are synthetic-account/API checks, not proof of production authentication, persistence, or provider behavior.
- Independent source and screenshot review found no unresolved blocker for this bounded patch. Final staged-content review and exact-head GitHub CI remain publication gates. The P0 commercial-launch blockers above remain unresolved.
