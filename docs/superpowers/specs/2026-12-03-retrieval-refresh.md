# Bounded, Nonblocking Retrieval Refresh

## Goal

Stop rebuilding unchanged knowledge embeddings and clearing the active index during every refresh. Preserve retrieval provenance, multilingual keyword fallback, bounded candidate selection and failure behavior without claiming unmeasured latency or memory improvements.

## Constraints

- Use Java 17 and LangChain4j 1.15.1 already present. Do not add another vector database, model dependency, thread pool, or database migration.
- Keep search(String,int) and SearchHit compatible with KnowledgeTool. Do not change scoring weights, the default 80-candidate limit, source metadata or the existing multilingual fallback.
- Keep comments, docs and commits in English. Preserve reviewed compatibility literals; do not remove multilingual handling to pass the content checker.
- No private files, user content, credentials, build output, logs or test artifacts in commits.

## Design

Use one model wrapper for this component's lifecycle. The installed AllMiniLmL6V2EmbeddingModel has a static underlying ONNX encoder and exposes no close method; do not invent native-session leak claims or use reflection to close library-owned resources.

Publish one immutable index snapshot after building a complete replacement. A scheduled refresh must not clear the active snapshot or hold a lock needed by ordinary searches throughout embedding work. Concurrent initializations/refreshes are single-flight: one builds, other first searches may return no vector hits immediately and use the existing keyword fallback. Do not queue an unbounded number of rebuilds.

Reuse embeddings for unchanged exact model input (title, subject, tags, chunk text), not merely chunk ID or an untrusted content_hash. Refresh metadata even when its vector can be reused. A successful empty result replaces the previous index with an empty snapshot. Drop removed/disabled records on successful refresh. Candidate selection remains bounded and invalid configured limits cannot cause an unbounded read. Reuse only entries within the current bounded snapshot, never accumulate an unbounded cache.

The absolute candidate limit is 512; configured values outside 1..512 use the existing default 80. Snapshot immutability includes detached metadata and vectors, not only an unmodifiable list. Mutating a mapper's source entity or a returned SearchHit.chunk must not change subsequent retrieval results.

On a recoverable refresh failure, retain the last complete snapshot for at most 600000 milliseconds from its last successful refresh; after this budget return no vector hits and allow the existing keyword fallback. Retry on a later scheduled refresh. Initial failure also falls back and can recover later. Propagate fatal JVM errors; do not expose raw query or knowledge content in diagnostics. This is a best-effort global knowledge cache, not an authorization boundary or an immediate deletion guarantee.

Use a monotonic elapsed-time source for the staleness budget; zero is a valid starting time, not an uninitialized sentinel. Remove raw query and exception-message logging from both vector retrieval and the adjacent KnowledgeTool keyword fallback; exception class and safe operation/category are sufficient diagnostics.

Queries must use one consistent snapshot per search. A slow refresh must not publish a partially built index, resurrect old data after a newer refresh or mutate vectors being read. Preserve model-input changes even if the stored content_hash was not updated.

## Acceptance

1. Repeated refresh of unchanged records produces zero document re-embedding calls after initial build. Query embedding still occurs normally.
2. Changing one document's model input re-embeds exactly that document; metadata-only changes update the hit without document re-embedding.
3. Deleted/disabled/duplicate/blank records and empty source snapshots produce bounded correct results.
4. Latches hold refresh document embedding while a search completes against the previous complete snapshot; no sleeps or fragile timing threshold is the oracle.
5. Concurrent refresh/first searches create at most one builder/model wrapper and do not accumulate waiting rebuilds.
6. An initial source/model build failure lets the search fall back immediately and a later refresh succeeds. A recoverable refresh failure with an existing snapshot retains it while non-expired, expires at the exact staleness boundary and recovers on a later successful refresh; fatal JVM errors propagate.
7. Existing Chinese-to-English keyword fallback tests and source provenance remain intact.
8. Report deterministic embedding-call counts as performance evidence; describe benchmark fixtures and never extrapolate them into a 1000-user capacity claim.
