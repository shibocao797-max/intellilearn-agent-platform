# Knowledge Retrieval Refresh

## Scope

KnowledgeVectorSearchService keeps a best-effort, process-local snapshot of enabled global knowledge chunks from MySQL. The existing KnowledgeTool search API, evidence metadata, vector minimum score, hybrid weights and multilingual keyword fallback remain compatible. This cache is not an authorization boundary or an immediate deletion guarantee.

## Refresh and Publication

The first eligible vector search attempts a lazy build. Scheduled refresh uses the existing edu.ai.rag.refresh-interval-ms setting, whose default is 300000 milliseconds. One nonblocking build gate covers both entry points. An overlapping build request returns immediately; an overlapping cold search can use keyword fallback. There is no extra executor, queued rebuild or new model dependency.

A builder reads bounded source records, constructs a complete replacement locally, then publishes its immutable entries and successful-refresh time together. Ordinary searches capture one snapshot and never wait for that build gate. A slow refresh leaves the old complete snapshot readable while it is within the age budget. Searches still perform their own query embedding; this change does not make inference asynchronous or establish a latency guarantee.

Exact model input is the existing newline-joined title, subject, tags and chunk text. The exact input string is the reuse key; neither chunk ID nor the stored content_hash establishes equality. Only vectors in the prior bounded snapshot are candidates for reuse. Metadata is captured afresh even when its vector is reused. Removed entries leave the reuse set after successful publication, and a successful empty source publishes an empty snapshot.

The snapshot stores detached immutable metadata, including timestamp values, and normalized private vector copies. Returned SearchHit chunks and their Date values are fresh objects. Mutating mapper entities, model-owned arrays or returned chunks cannot alter subsequent retrieval results. Request-only BaseEntity.params are not knowledge-source metadata and are not cached.

## Bounds and Failure Behavior

edu.ai.rag.vector-candidate-limit accepts 1 through 512, inclusive. Other values use the existing default 80 before calling the mapper. The builder independently caps its iteration if a mapper returns too many rows, and excludes null rows, missing IDs, duplicate IDs, disabled rows and blank chunk text.

Snapshot age uses System.nanoTime elapsed time. The age limit is 600000 milliseconds from the last successful publication, with zero and negative initial clock values both valid. A snapshot is unavailable at the exact limit and later. Failed refreshes do not extend this deadline or publish partial work. A new successful publication starts a new age budget, including an unchanged or empty refresh.

A recoverable initial failure returns no vector hits, allowing keyword fallback. It is not retried on every query: a later scheduled refresh can recover. A recoverable query failure also returns no vector hits without discarding the prior complete snapshot. Recoverable refresh failures retain the prior bounded snapshot for reuse and reads within its age budget. VirtualMachineError and ThreadDeath propagate, and the build gate is released even after failure.

Vector and adjacent keyword-retrieval diagnostics contain only a fixed operation message, exception class or safe count. They do not log queries, knowledge text, exception messages or attached throwables. The existing Chinese-to-English keyword expansion and reviewed compatibility literals are unchanged.

## Installed Model Ownership

The service lazily constructs one successful AllMiniLmL6V2EmbeddingModel wrapper and reuses it across refreshes. If wrapper creation fails, a later scheduled refresh may retry. The installed LangChain4j embedding artifact is 1.15.1-beta25, alongside LangChain4j core 1.15.1. Its model class owns a static underlying ONNX encoder and exposes no public close method, including through AbstractInProcessEmbeddingModel. The service does not close library-owned resources by reflection, and repeated wrapper construction is not presented as evidence of a native-session leak.

## Deterministic Work Evidence

KnowledgeVectorSearchServiceTest uses the real source filtering, reuse, normalization, scoring and publication logic with a counting/blocking EmbeddingModel double only at the external model boundary. Synthetic references have distinct title/body input. The hand-derived document and query vector is [3, 4], whose normalized dot product is 1. Latches hold embedding work for concurrency assertions; tests do not sleep.

The 80-document fixture measured document embedding calls as follows:

| Operation | Document Embedding Calls |
| --- | ---: |
| Initial complete build | 80 |
| Refresh with all exact inputs unchanged | 0 |
| Refresh with one changed body and unchanged stored hash | 1 |

Query embeddings remain independent of those counts. These deterministic counts demonstrate avoided document embedding work only. They are not a throughput, latency, heap, native-memory or concurrent-user capacity benchmark.

Focused validation runs KnowledgeVectorSearchServiceTest and the unchanged 14-scenario KnowledgeToolKeywordFallbackTest. Full backend verification and release-content checks are also required before integrating the change; their exact commands and results belong in the implementation report.
