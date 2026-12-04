# Retrieval Refresh Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Publish bounded complete retrieval snapshots and reuse unchanged document embeddings without blocking active queries during refresh.

**Architecture:** One model wrapper and a single-flight builder produce immutable snapshots outside the publication lock. Input fingerprints reuse bounded prior vectors; recoverable failure has an explicit staleness budget and keyword fallback.

**Tech Stack:** Java 17, existing LangChain4j embedding model, MyBatis, JUnit concurrency tests.

**Spec:** `docs/superpowers/specs/2026-12-03-retrieval-refresh.md`

## Global Constraints

- Use Java 17 and LangChain4j 1.15.1 already present. Do not add another vector database, model dependency, thread pool, or database migration.
- Keep search(String,int) and SearchHit compatible with KnowledgeTool. Do not change scoring weights, the default 80-candidate limit, source metadata or the existing multilingual fallback.
- Keep comments, docs and commits in English. Preserve reviewed compatibility literals; do not remove multilingual handling to pass the content checker.
- No private files, user content, credentials, build output, logs or test artifacts in commits.

### Task 1: Incremental Single-Flight Knowledge Snapshots

**Files:**
- Modify: `ruoyi-system/src/main/java/com/ruoyi/system/ai/tool/KnowledgeVectorSearchService.java`
- Modify: `ruoyi-system/src/main/java/com/ruoyi/system/ai/tool/KnowledgeTool.java` only for retrieval-log privacy
- Create: a focused model/index collaborator in the same package only if it removes lifecycle or snapshot complexity
- Test: `ruoyi-system/src/test/java/com/ruoyi/system/ai/tool/KnowledgeVectorSearchServiceTest.java`
- Preserve and run: `ruoyi-system/src/test/java/com/ruoyi/system/ai/tool/KnowledgeToolKeywordFallbackTest.java`
- Create: `docs/maintenance/retrieval-refresh.md`

**Interfaces:**
- Consumes: EduKnowledgeChunkMapper.selectEnabledKnowledgeChunks(Integer), existing EmbeddingModel and configured candidate/min-score/refresh interval.
- Produces: unchanged search(String,int) and SearchHit; complete immutable snapshot publication and bounded input-based vector reuse.

- [x] **Step 1: Write failing behavioral tests using a counting/blocking EmbeddingModel double at the external model boundary.** Keep real retrieval/index logic. Derive vector fixtures by hand and use latches plus a controllable clock, not Thread.sleep.

```text
initial documents A,B -> 2 document embeddings
refresh unchanged A,B -> +0 document embeddings
refresh A changed,B metadata changed -> +1 document embedding; B metadata current
initial source/model build fails -> initial search keyword-falls-back; next successful refresh publishes vector hits
block next document refresh -> concurrent search returns old complete hits before release
refresh source empty -> search no longer returns A or B
refresh failure -> old snapshot allowed before 600000ms, no vector hits at/after budget
two overlapping refreshes -> only one source read/build; later refresh can recover
mutate source entity or returned hit -> active snapshot and subsequent results unchanged
configured limit outside 1..512 -> mapper receives 80, never an unbounded limit
model/mapper exception containing query -> captured logs contain neither query nor payload
```

- [x] **Step 2: Implement one builder and atomic snapshot publication.** Reuse vectors by exact input fingerprint and bounded prior snapshot only. Ensure query reads one stable snapshot, normalization does not mutate shared vectors, successful empty refresh replaces old state, and failures do not create an unbounded disabled state or retry loop. Avoid adding test-only cleanup methods to production classes.

```text
try acquire build gate; if already held, return/fallback immediately
read bounded source -> reuse unchanged vectors -> build replacement locally
publish complete snapshot and successful-refresh timestamp atomically
on recoverable failure retain previous snapshot within staleness budget; an empty initial state remains retryable
always release build gate; rethrow fatal JVM errors
```

- [x] **Step 3: Verify behavior and measured work reduction.** Run focused retrieval tests, existing multilingual fallback tests and full backend verify. Report actual embedding-call counts for a synthetic 80-document unchanged refresh and one-document change. Run release-content checks and git diff --check. Do not claim throughput or percentage latency gains from these counts.
- [x] **Step 4: Document and commit.** Explain cache freshness/staleness semantics, fallback, source limits, installed model ownership, and the exact performance evidence. Stage only named task files and its spec/plan; include red/green commands and self-review in the report.

## Validation Evidence

The implementer observed failing retrieval behavior before implementing snapshots: unchanged refresh embedded the same input twice, the 80-document unchanged refresh performed 80 embeddings, concurrent searches timed out while a build latch was held, refresh failure removed previous hits, invalid limits reached the mapper, normalization changed model-owned output, and diagnostics included private markers.

The focused retrieval suite then passed 41 tests: 27 vector-index cases and the unchanged 14 multilingual keyword-fallback cases, with no failures, errors or skips. The synthetic fixture measured 80 document embeddings initially, 0 for an unchanged refresh, and 1 for a single changed document. Full backend verify passed 318 tests across 26 Surefire reports with zero failures, errors or skips, using only isolated MySQL/Redis fixtures. The host JVM was Java 21 targeting Java 17; the controller owns the separate combined Java 17 acceptance gate.

Release-content validation passed for 946 files after staging the scoped new task files, all 15 Python checker tests passed, and git diff --check passed. Detailed RED/GREEN commands, log paths, model ownership inspection and self-review are recorded in the ignored implementation report. These counts do not establish latency, memory or concurrent-user capacity improvements.
