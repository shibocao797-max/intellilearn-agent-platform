package com.ruoyi.system.ai.tool;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.ruoyi.system.domain.EduKnowledgeChunk;
import com.ruoyi.system.mapper.EduKnowledgeChunkMapper;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class KnowledgeVectorSearchServiceTest
{
    @Test
    void unchangedRefreshReusesExactInputsAndRefreshesMetadata() throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"), chunk(2, "Beta"));
        f.service.refreshIndex();
        assertEquals(2, f.model.documentCalls.get());
        f.service.refreshIndex();
        assertEquals(2, f.model.documentCalls.get(), "Unchanged input must not be embedded again");
        f.mapper.chunks.get(0).setChunkText("Revised reference");
        EduKnowledgeChunk metadata = f.mapper.chunks.get(1);
        metadata.setSourceName("Updated publisher");
        metadata.setSourceUrl("https://example.test/revised");
        metadata.setSourceType("official_doc");
        metadata.setGradeLevel("advanced");
        metadata.setChunkIndex(7);
        metadata.setTrustLevel("high");
        metadata.setUpdateTime(new Date(456));
        f.service.refreshIndex();
        assertEquals(3, f.model.documentCalls.get(), "One changed input requires one embedding");
        List<KnowledgeVectorSearchService.SearchHit> hits = f.service.search("lookup", 2);
        assertEquals(2L, hits.get(0).chunk().getId());
        assertEquals(0.84, hits.get(0).score(), 0.000001);
        EduKnowledgeChunk hit = hits.get(0).chunk();
        assertEquals("Updated publisher", hit.getSourceName());
        assertEquals("https://example.test/revised", hit.getSourceUrl());
        assertEquals("official_doc", hit.getSourceType());
        assertEquals("advanced", hit.getGradeLevel());
        assertEquals(7, hit.getChunkIndex());
        assertEquals(new Date(456), hit.getUpdateTime());
        assertEquals("vector_hybrid", hits.get(0).mode());
        assertEquals(1, f.model.queryCalls.get());
        assertEquals(1, f.creations.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"title", "subject", "tags", "body"})
    void allModelInputsInvalidateReuseWithoutTrustingTheStoredHash(String field) throws Exception
    {
        EduKnowledgeChunk source = chunk(1, "Alpha");
        source.setContentHash("unchanged-stored-hash");
        Fixture f = fixture(source);
        f.service.refreshIndex();
        switch (field)
        {
            case "title" -> source.setTitle("New title");
            case "subject" -> source.setSubject("New subject");
            case "tags" -> source.setTags("New tags");
            case "body" -> source.setChunkText("New body");
            default -> fail("Unexpected fixture");
        }
        f.service.refreshIndex();
        assertEquals(2, f.model.documentCalls.get());
        assertEquals(1, f.service.search("lookup", 1).size());
    }

    @Test
    void eightyDocumentsMeasureInitialUnchangedAndSingleChangeWork() throws Exception
    {
        Fixture f = fixture();
        f.mapper.chunks = documents(80);
        f.service.refreshIndex();
        int initial = f.model.documentCalls.get();
        f.service.refreshIndex();
        int unchanged = f.model.documentCalls.get() - initial;
        f.mapper.chunks.get(40).setChunkText("Changed synthetic reference");
        f.service.refreshIndex();
        int changed = f.model.documentCalls.get() - initial - unchanged;
        assertEquals(80, initial);
        assertEquals(0, unchanged);
        assertEquals(1, changed);
        assertEquals(80, f.service.search("lookup", 80).size());
        System.out.println("Synthetic retrieval document embeddings: initial=" + initial
                + ", unchanged=" + unchanged + ", one-change=" + changed);
    }

    @Test
    void blockedRefreshKeepsOldCompleteSnapshotAndRejectsOverlappingBuilds() throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"), chunk(2, "Beta"));
        f.service.refreshIndex();
        f.mapper.chunks = List.of(chunk(3, "Gamma"), chunk(4, "Delta"));
        Block block = f.model.blockNextDocument();
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try
        {
            Future<?> refresh = workers.submit(f.service::refreshIndex);
            assertTrue(block.entered.await(5, TimeUnit.SECONDS));
            Future<List<Long>> concurrent = workers.submit(() -> {
                f.service.refreshIndex();
                return ids(f.service.search("lookup", 10));
            });
            assertEquals(List.of(1L, 2L), concurrent.get(5, TimeUnit.SECONDS),
                    "Concurrent operations must finish while the builder is held by the latch");
            assertEquals(2, f.mapper.sourceCalls.get());
            block.release.countDown();
            refresh.get(5, TimeUnit.SECONDS);
            assertEquals(List.of(3L, 4L), ids(f.service.search("lookup", 10)));
            f.service.refreshIndex();
            assertEquals(3, f.mapper.sourceCalls.get());
        }
        finally
        {
            block.release.countDown();
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void overlappingColdSearchFallsBackWithoutCreatingAnotherModel() throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"));
        Block block = f.model.blockNextDocument();
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try
        {
            Future<List<KnowledgeVectorSearchService.SearchHit>> first =
                    workers.submit(() -> f.service.search("lookup", 1));
            assertTrue(block.entered.await(5, TimeUnit.SECONDS));
            Future<List<KnowledgeVectorSearchService.SearchHit>> second =
                    workers.submit(() -> f.service.search("lookup", 1));
            assertTrue(second.get(5, TimeUnit.SECONDS).isEmpty());
            assertEquals(1, f.mapper.sourceCalls.get());
            assertEquals(1, f.creations.get());
            block.release.countDown();
            assertEquals(List.of(1L), ids(first.get(5, TimeUnit.SECONDS)));
        }
        finally
        {
            block.release.countDown();
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void initialSourceFailureUsesKeywordFallbackUntilLaterRefreshRecovers() throws Exception
    {
        EduKnowledgeChunk source = chunk(1, "Alpha");
        Fixture f = fixture(source);
        f.mapper.sourceFailure = new IllegalStateException("unavailable");
        f.mapper.keywordChunks = List.of(source);
        KnowledgeTool tool = new KnowledgeTool();
        set(tool, "knowledgeChunkMapper", f.mapper);
        set(tool, "vectorSearchService", f.service);
        assertEquals("keyword_fallback", tool.retrieveEvidence("lookup", 1).get(0).get("retrievalMode"));
        assertTrue(f.service.search("lookup", 1).isEmpty());
        assertEquals(1, f.mapper.sourceCalls.get(), "Failed cold builds must not retry on every query");
        f.mapper.sourceFailure = null;
        f.service.refreshIndex();
        assertEquals("vector_hybrid", tool.retrieveEvidence("lookup", 1).get(0).get("retrievalMode"));
        assertEquals(2, f.mapper.sourceCalls.get());
    }

    @Test
    void initialModelCreationFailureCanRecoverOnLaterRefresh() throws Exception
    {
        SourceMapper mapper = new SourceMapper();
        mapper.chunks = List.of(chunk(1, "Alpha"));
        CountingModel model = new CountingModel();
        AtomicInteger attempts = new AtomicInteger();
        KnowledgeVectorSearchService service = service(mapper, () -> {
            if (attempts.incrementAndGet() == 1) throw new IllegalStateException("unavailable");
            return model;
        }, new AtomicLong());
        assertTrue(service.search("lookup", 1).isEmpty());
        assertTrue(service.search("lookup", 1).isEmpty());
        assertEquals(1, attempts.get());
        service.refreshIndex();
        assertEquals(List.of(1L), ids(service.search("lookup", 1)));
        assertEquals(2, attempts.get());
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -900000000000L})
    void failedRefreshExpiresAtExactMonotonicBoundaryAndCanRecover(long start) throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"));
        f.clock.set(start);
        f.service.refreshIndex();
        f.clock.set(start + TimeUnit.MILLISECONDS.toNanos(500000));
        f.mapper.sourceFailure = new IllegalStateException("unavailable");
        f.service.refreshIndex();
        f.clock.set(start + TimeUnit.MILLISECONDS.toNanos(599999));
        assertEquals(List.of(1L), ids(f.service.search("lookup", 1)));
        f.clock.set(start + TimeUnit.MILLISECONDS.toNanos(600000));
        assertTrue(f.service.search("lookup", 1).isEmpty());
        f.clock.incrementAndGet();
        assertTrue(f.service.search("lookup", 1).isEmpty());
        assertEquals(2, f.mapper.sourceCalls.get());
        f.mapper.sourceFailure = null;
        f.service.refreshIndex();
        assertEquals(List.of(1L), ids(f.service.search("lookup", 1)));
        assertEquals(1, f.model.documentCalls.get());
    }

    @Test
    void partiallyBuiltReplacementNeverPublishesAfterModelFailure() throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"));
        f.service.refreshIndex();
        f.mapper.chunks = List.of(chunk(2, "Beta"), chunk(3, "Gamma"));
        f.model.failDocumentAt = 3;
        f.service.refreshIndex();
        assertEquals(List.of(1L), ids(f.service.search("lookup", 10)));
        f.model.failDocumentAt = 0;
        f.service.refreshIndex();
        assertEquals(List.of(2L, 3L), ids(f.service.search("lookup", 10)));
    }

    @Test
    void sourceAndReturnedHitMutationCannotChangePublishedMetadataOrVectors() throws Exception
    {
        EduKnowledgeChunk source = chunk(1, "Alpha");
        source.setCreateTime(new Date(123));
        source.setUpdateTime(new Date(456));
        Fixture f = fixture(source);
        f.service.refreshIndex();
        assertArrayEquals(new float[] {3, 4}, f.model.rawDocumentVector,
                "Normalization must not mutate model-owned output");
        source.setTitle("Changed outside the snapshot");
        source.setChunkText("Changed reference outside the snapshot");
        source.getCreateTime().setTime(999);
        source.getUpdateTime().setTime(999);
        f.model.rawDocumentVector[0] = -50;
        EduKnowledgeChunk first = f.service.search("lookup", 1).get(0).chunk();
        assertEquals("Alpha", first.getTitle());
        assertEquals(new Date(123), first.getCreateTime());
        first.setTitle("Changed returned hit");
        first.setChunkText("Changed returned reference");
        first.getCreateTime().setTime(888);
        first.getUpdateTime().setTime(888);
        first.getParams().put("external", new ArrayList<>());
        KnowledgeVectorSearchService.SearchHit second = f.service.search("lookup", 1).get(0);
        assertEquals("Alpha", second.chunk().getTitle());
        assertEquals("Reference Alpha", second.chunk().getChunkText());
        assertEquals(new Date(123), second.chunk().getCreateTime());
        assertEquals(new Date(456), second.chunk().getUpdateTime());
        assertTrue(second.chunk().getParams().isEmpty());
        assertEquals(0.78, second.score(), 0.000001);
        assertArrayEquals(new float[] {3, 4}, f.model.rawQueryVector);
    }

    @Test
    void emptyRefreshRemovesOldEntriesAndDropsTheirReuseCache() throws Exception
    {
        EduKnowledgeChunk source = chunk(1, "Alpha");
        Fixture f = fixture(source);
        f.service.refreshIndex();
        f.mapper.chunks = List.of();
        f.service.refreshIndex();
        assertTrue(f.service.search("lookup", 5).isEmpty());
        f.mapper.chunks = List.of(source);
        f.service.refreshIndex();
        assertEquals(2, f.model.documentCalls.get());
        assertEquals(List.of(1L), ids(f.service.search("lookup", 5)));
    }

    @Test
    void duplicateDisabledBlankAndMissingRecordsAreExcludedAndRemovalsStayRemoved() throws Exception
    {
        EduKnowledgeChunk blank = chunk(3, "Blank");
        blank.setChunkText(" ");
        EduKnowledgeChunk missingId = chunk(4, "Missing");
        missingId.setId(null);
        EduKnowledgeChunk disabled = chunk(5, "Disabled");
        disabled.setEnabled("1");
        Fixture f = fixture(chunk(1, "Alpha"), chunk(1, "Duplicate"),
                chunk(2, "Beta"), blank, missingId, disabled, null);
        f.service.refreshIndex();
        assertEquals(List.of(1L, 2L), ids(f.service.search("lookup", 10)));
        assertEquals(2, f.model.documentCalls.get());
        f.mapper.chunks = List.of(chunk(2, "Beta"));
        f.service.refreshIndex();
        assertEquals(List.of(2L), ids(f.service.search("lookup", 10)));
        assertEquals(2, f.model.documentCalls.get());
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 513, Integer.MAX_VALUE})
    void invalidLimitsUseBoundedDefaultEvenIfSourceIgnoresLimit(int configured) throws Exception
    {
        assertBoundedSource(configured, 80);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 512})
    void validLimitBoundariesArePreserved(int configured) throws Exception
    {
        assertBoundedSource(configured, configured);
    }

    @Test
    void fatalBuildAndQueryErrorsPropagateAndReleaseTheBuildGate() throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"));
        f.mapper.sourceFailure = new OutOfMemoryError("synthetic fatal error");
        assertThrows(OutOfMemoryError.class, f.service::refreshIndex);
        f.mapper.sourceFailure = null;
        f.service.refreshIndex();
        f.model.queryFailure = new ThreadDeath();
        assertThrows(ThreadDeath.class, () -> f.service.search("lookup", 1));
        f.model.queryFailure = null;
        assertEquals(List.of(1L), ids(f.service.search("lookup", 1)));
    }

    @Test
    void recoverableNonExceptionModelErrorsAllowLaterRefreshRecovery() throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"));
        f.model.documentFailure = new LinkageError("synthetic model load failure");
        assertTrue(f.service.search("lookup", 1).isEmpty());
        f.model.documentFailure = null;
        f.service.refreshIndex();
        assertEquals(List.of(1L), ids(f.service.search("lookup", 1)));
    }

    @Test
    void vectorAndKeywordDiagnosticsExcludeQueryPayloadAndExceptionMessages() throws Exception
    {
        String query = "private-query-marker";
        String payload = "private-knowledge-marker";
        Fixture f = fixture(chunk(1, payload));
        Logger vectorLogger = (Logger) LoggerFactory.getLogger(KnowledgeVectorSearchService.class);
        Logger keywordLogger = (Logger) LoggerFactory.getLogger(KnowledgeTool.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        vectorLogger.addAppender(logs);
        keywordLogger.addAppender(logs);
        try
        {
            f.mapper.sourceFailure = new IllegalStateException(query + payload);
            assertTrue(f.service.search(query, 1).isEmpty());
            f.mapper.sourceFailure = null;
            f.service.refreshIndex();
            f.model.queryFailure = new IllegalArgumentException(query + payload);
            assertTrue(f.service.search(query, 1).isEmpty());
            f.model.queryFailure = new LinkageError(query + payload);
            assertTrue(f.service.search(query, 1).isEmpty());
            f.model.queryFailure = null;
            f.mapper.chunks = List.of(chunk(2, "Changed"));
            f.model.documentFailure = new IllegalStateException(query + payload);
            f.service.refreshIndex();
            KnowledgeTool tool = new KnowledgeTool();
            set(tool, "knowledgeChunkMapper", f.mapper);
            f.mapper.keywordFailure = new IllegalStateException(query + payload);
            assertTrue(tool.search(query, 1).isEmpty());
            assertTrue(logs.list.size() >= 5);
            for (ILoggingEvent event : logs.list)
            {
                assertFalse(event.getFormattedMessage().contains(query));
                assertFalse(event.getFormattedMessage().contains(payload));
                assertNull(event.getThrowableProxy());
                if (event.getArgumentArray() != null)
                {
                    for (Object argument : event.getArgumentArray())
                    {
                        assertFalse(String.valueOf(argument).contains(query));
                        assertFalse(String.valueOf(argument).contains(payload));
                    }
                }
            }
        }
        finally
        {
            vectorLogger.detachAppender(logs);
            keywordLogger.detachAppender(logs);
            logs.stop();
        }
    }

    @Test
    void disabledSearchAndInvalidQueriesDoNotInitializeTheSource() throws Exception
    {
        Fixture f = fixture(chunk(1, "Alpha"));
        assertTrue(f.service.search(null, 1).isEmpty());
        assertTrue(f.service.search(" ", 1).isEmpty());
        assertTrue(f.service.search("lookup", 0).isEmpty());
        set(f.service, "vectorEnabled", false);
        assertTrue(f.service.search("lookup", 1).isEmpty());
        f.service.refreshIndex();
        assertEquals(0, f.mapper.sourceCalls.get());
        assertEquals(0, f.creations.get());
    }

    private static void assertBoundedSource(int configured, int expected) throws Exception
    {
        Fixture f = fixture();
        f.mapper.chunks = documents(513);
        set(f.service, "vectorCandidateLimit", configured);
        f.service.refreshIndex();
        assertEquals(expected, f.mapper.lastLimit);
        assertEquals(expected, f.model.documentCalls.get());
        assertEquals(expected, f.service.search("lookup", 1000).size());
    }

    private static List<EduKnowledgeChunk> documents(int count)
    {
        List<EduKnowledgeChunk> chunks = new ArrayList<>();
        for (int i = 1; i <= count; i++) chunks.add(chunk(i, "Document " + i));
        return chunks;
    }

    private static Fixture fixture(EduKnowledgeChunk... chunks) throws Exception
    {
        SourceMapper mapper = new SourceMapper();
        mapper.chunks = new ArrayList<>(Arrays.asList(chunks));
        CountingModel model = new CountingModel();
        AtomicLong clock = new AtomicLong();
        AtomicInteger creations = new AtomicInteger();
        KnowledgeVectorSearchService service = service(mapper, () -> {
            creations.incrementAndGet();
            return model;
        }, clock);
        return new Fixture(service, mapper, model, clock, creations);
    }

    private static KnowledgeVectorSearchService service(SourceMapper mapper, Supplier<EmbeddingModel> models,
                                                        AtomicLong clock) throws Exception
    {
        KnowledgeVectorSearchService service = new KnowledgeVectorSearchService(models, clock::get);
        set(service, "knowledgeChunkMapper", mapper);
        set(service, "vectorEnabled", true);
        set(service, "vectorCandidateLimit", 80);
        set(service, "vectorMinScore", 0.18);
        return service;
    }

    private static EduKnowledgeChunk chunk(long id, String title)
    {
        EduKnowledgeChunk chunk = new EduKnowledgeChunk();
        chunk.setId(id);
        chunk.setTitle(title);
        chunk.setSubject("Synthetic subject");
        chunk.setTags("synthetic,reference");
        chunk.setChunkText("Reference " + title);
        chunk.setSourceName("Synthetic publisher");
        chunk.setSourceType("manual");
        chunk.setSourceUrl("https://example.test/reference/" + id);
        chunk.setTrustLevel("low");
        chunk.setEnabled("0");
        return chunk;
    }

    private static List<Long> ids(List<KnowledgeVectorSearchService.SearchHit> hits)
    {
        return hits.stream().map(hit -> hit.chunk().getId()).toList();
    }

    private static void set(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private record Fixture(KnowledgeVectorSearchService service, SourceMapper mapper, CountingModel model,
                           AtomicLong clock, AtomicInteger creations) {}

    private static final class Block
    {
        private final CountDownLatch entered = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);
    }

    private static final class CountingModel implements EmbeddingModel
    {
        private final AtomicInteger documentCalls = new AtomicInteger();
        private final AtomicInteger queryCalls = new AtomicInteger();
        private final float[] rawDocumentVector = {3, 4};
        private final float[] rawQueryVector = {3, 4};
        private volatile Block nextDocument;
        private volatile int failDocumentAt;
        private volatile Throwable documentFailure;
        private volatile Throwable queryFailure;

        private Block blockNextDocument()
        {
            Block block = new Block();
            nextDocument = block;
            return block;
        }

        @Override
        public Response<List<Embedding>> embedAll(List<TextSegment> segments)
        {
            List<Embedding> vectors = new ArrayList<>();
            for (TextSegment segment : segments)
            {
                boolean document = segment.text().contains("\n");
                if (document)
                {
                    int call = documentCalls.incrementAndGet();
                    Block block = nextDocument;
                    if (block != null)
                    {
                        nextDocument = null;
                        block.entered.countDown();
                        try
                        {
                            if (!block.release.await(15, TimeUnit.SECONDS))
                                throw new AssertionError("Test did not release the blocked embedding");
                        }
                        catch (InterruptedException e)
                        {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException("Embedding interrupted", e);
                        }
                    }
                    throwFailure(documentFailure);
                    if (call == failDocumentAt) throw new IllegalStateException("Synthetic embedding failure");
                }
                else
                {
                    queryCalls.incrementAndGet();
                    throwFailure(queryFailure);
                }
                vectors.add(Embedding.from(document ? rawDocumentVector : rawQueryVector));
            }
            return Response.from(vectors);
        }
    }

    private static void throwFailure(Throwable failure)
    {
        if (failure instanceof Error error) throw error;
        if (failure instanceof RuntimeException exception) throw exception;
    }

    private static final class SourceMapper implements EduKnowledgeChunkMapper
    {
        private volatile List<EduKnowledgeChunk> chunks = List.of();
        private volatile List<EduKnowledgeChunk> keywordChunks = List.of();
        private volatile Throwable sourceFailure;
        private volatile Throwable keywordFailure;
        private final AtomicInteger sourceCalls = new AtomicInteger();
        private int lastLimit;

        @Override
        public List<EduKnowledgeChunk> selectEnabledKnowledgeChunks(Integer limit)
        {
            lastLimit = limit;
            sourceCalls.incrementAndGet();
            throwFailure(sourceFailure);
            return chunks;
        }

        @Override
        public List<EduKnowledgeChunk> searchKnowledgeChunks(List<String> keywords, Integer limit)
        {
            throwFailure(keywordFailure);
            return keywordChunks;
        }

        @Override public List<EduKnowledgeChunk> selectKnowledgeChunkList(EduKnowledgeChunk value) { return List.of(); }
        @Override public int insertKnowledgeChunk(EduKnowledgeChunk value) { return 0; }
    }
}
