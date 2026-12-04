package com.ruoyi.system.ai.tool;

import com.ruoyi.system.domain.EduKnowledgeChunk;
import com.ruoyi.system.mapper.EduKnowledgeChunkMapper;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Lightweight in-process vector retrieval for the education knowledge base.
 *
 * It keeps the MySQL knowledge table as the source of truth and lazily builds
 * an in-memory vector index. Any non-fatal failure should degrade to keyword
 * retrieval instead of breaking the main chat workflow.
 */
@Component
public class KnowledgeVectorSearchService
{
    private static final Logger log = LoggerFactory.getLogger(KnowledgeVectorSearchService.class);
    private static final int DEFAULT_CANDIDATE_LIMIT = 80;
    private static final int MAX_CANDIDATE_LIMIT = 512;
    private static final long MAX_SNAPSHOT_AGE_NANOS = TimeUnit.MILLISECONDS.toNanos(600000);

    @Autowired
    private EduKnowledgeChunkMapper knowledgeChunkMapper;

    @Value("${edu.ai.rag.vector-enabled:true}")
    private boolean vectorEnabled;

    @Value("${edu.ai.rag.vector-candidate-limit:80}")
    private int vectorCandidateLimit;

    @Value("${edu.ai.rag.vector-min-score:0.18}")
    private double vectorMinScore;

    private volatile IndexSnapshot snapshot;
    private volatile boolean initializationAttempted;
    private final AtomicBoolean building = new AtomicBoolean();
    private EmbeddingModel embeddingModel;
    private final Supplier<EmbeddingModel> modelFactory;
    private final LongSupplier nanoTime;

    public KnowledgeVectorSearchService()
    {
        this(AllMiniLmL6V2EmbeddingModel::new, System::nanoTime);
    }

    KnowledgeVectorSearchService(Supplier<EmbeddingModel> modelFactory, LongSupplier nanoTime)
    {
        this.modelFactory = modelFactory;
        this.nanoTime = nanoTime;
    }

    public List<SearchHit> search(String query, int topK)
    {
        try
        {
            if (!vectorEnabled || !hasText(query) || topK <= 0)
            {
                return List.of();
            }
            IndexSnapshot current = snapshot;
            if (current == null && !initializationAttempted)
            {
                buildIndex(true);
                current = snapshot;
            }
            if (current == null || current.entries.isEmpty()
                    || nanoTime.getAsLong() - current.refreshedAt >= MAX_SNAPSHOT_AGE_NANOS)
            {
                return List.of();
            }

            float[] queryVector = embed(query);
            List<String> keywords = extractKeywords(query);
            List<SearchHit> hits = new ArrayList<>();
            for (VectorEntry entry : current.entries)
            {
                double score = cosine(queryVector, entry.vector);
                double hybridScore = score * 0.78
                        + keywordScore(entry.searchText, keywords) * 0.16
                        + trustBoost(entry.chunk.trustLevel);
                if (score >= vectorMinScore)
                {
                    hits.add(new SearchHit(entry.chunk.toChunk(), hybridScore, "vector_hybrid"));
                }
            }
            return hits.stream()
                    .sorted(Comparator.comparingDouble(SearchHit::score).reversed())
                    .limit(topK)
                    .toList();
        }
        catch (Throwable t)
        {
            if (isFatalJvmError(t))
            {
                throw t;
            }
            log.warn("Vector search failed; using keyword fallback, category={}", t.getClass().getName());
            return List.of();
        }
    }

    private void buildIndex(boolean initialOnly)
    {
        if (!building.compareAndSet(false, true))
        {
            return;
        }
        try
        {
            if (initialOnly && initializationAttempted)
            {
                return;
            }
            initializationAttempted = true;
            IndexSnapshot previous = snapshot;
            Map<String, float[]> reusable = new HashMap<>();
            if (previous != null)
            {
                for (VectorEntry entry : previous.entries)
                {
                    reusable.put(entry.searchText, entry.vector);
                }
            }
            int limit = vectorCandidateLimit >= 1 && vectorCandidateLimit <= MAX_CANDIDATE_LIMIT
                    ? vectorCandidateLimit : DEFAULT_CANDIDATE_LIMIT;
            List<EduKnowledgeChunk> chunks = knowledgeChunkMapper.selectEnabledKnowledgeChunks(limit);
            List<VectorEntry> entries = new ArrayList<>();
            Set<Long> seen = new LinkedHashSet<>();
            for (int i = 0; i < Math.min(limit, chunks.size()); i++)
            {
                EduKnowledgeChunk source = chunks.get(i);
                if (source == null || source.getId() == null || !"0".equals(source.getEnabled())
                        || !hasText(source.getChunkText()) || !seen.add(source.getId()))
                {
                    continue;
                }
                ChunkSnapshot chunk = ChunkSnapshot.from(source);
                String searchText = toEmbeddingText(chunk);
                float[] vector = reusable.get(searchText);
                if (vector == null)
                {
                    if (embeddingModel == null)
                    {
                        embeddingModel = modelFactory.get();
                    }
                    vector = embed(searchText);
                }
                entries.add(new VectorEntry(chunk, vector, searchText));
            }
            snapshot = new IndexSnapshot(List.copyOf(entries), nanoTime.getAsLong());
            log.info("Knowledge vector snapshot refreshed with {} chunks", entries.size());
        }
        catch (Throwable t)
        {
            if (isFatalJvmError(t))
            {
                throw t;
            }
            log.warn("Knowledge vector refresh failed; retaining bounded snapshot, category={}",
                    t.getClass().getName());
        }
        finally
        {
            building.set(false);
        }
    }

    /** Refresh the in-memory index so knowledge changes take effect without restart. */
    @Scheduled(fixedDelayString = "${edu.ai.rag.refresh-interval-ms:300000}")
    public void refreshIndex()
    {
        if (!vectorEnabled)
        {
            return;
        }
        buildIndex(false);
    }

    private float[] embed(String text)
    {
        Embedding embedding = embeddingModel.embed(text).content();
        float[] vector = embedding.vector().clone();
        normalize(vector);
        return vector;
    }

    private String toEmbeddingText(ChunkSnapshot chunk)
    {
        return nullToEmpty(chunk.title) + "\n"
                + nullToEmpty(chunk.subject) + "\n"
                + nullToEmpty(chunk.tags) + "\n"
                + nullToEmpty(chunk.chunkText);
    }

    private List<String> extractKeywords(String query)
    {
        if (!hasText(query))
        {
            return List.of();
        }
        Set<String> keywords = new LinkedHashSet<>();
        String text = query.trim();
        String[] knownTerms = {
                "Python", "Java", "C", "SQL", "machine learning", "binary tree", "bubble sort", "pointer",
                "array", "linked list", "tree", "queue", "recursion", "sorting", "algorithm",
                "multithreading", "thread", "process", "database", "neural network", "regression",
                "classification", "supervised learning", "unsupervised learning"
        };
        for (String term : knownTerms)
        {
            if (text.contains(term))
            {
                keywords.add(term);
            }
        }
        String normalized = text.replaceAll("[，。！？；：,.!?;:\\[\\]{}()（）\"'`\\r\\n\\t]", " ");
        for (String token : normalized.split("\\s+"))
        {
            String value = token.trim();
            if (value.length() >= 2 && value.length() <= 24)
            {
                keywords.add(value);
            }
        }
        return new ArrayList<>(keywords);
    }

    private double keywordScore(String text, List<String> keywords)
    {
        if (!hasText(text) || keywords == null || keywords.isEmpty())
        {
            return 0.0;
        }
        String lower = text.toLowerCase();
        int hit = 0;
        for (String keyword : keywords)
        {
            if (hasText(keyword) && lower.contains(keyword.toLowerCase()))
            {
                hit++;
            }
        }
        return Math.min(1.0, hit / Math.max(3.0, keywords.size()));
    }

    private double trustBoost(String trustLevel)
    {
        if ("high".equalsIgnoreCase(trustLevel))
        {
            return 0.06;
        }
        if ("medium".equalsIgnoreCase(trustLevel))
        {
            return 0.03;
        }
        return 0.0;
    }

    private double cosine(float[] a, float[] b)
    {
        if (a == null || b == null || a.length == 0 || a.length != b.length)
        {
            return 0.0;
        }
        double dot = 0.0;
        for (int i = 0; i < a.length; i++)
        {
            dot += a[i] * b[i];
        }
        return dot;
    }

    private void normalize(float[] vector)
    {
        double norm = 0.0;
        for (float v : vector)
        {
            norm += v * v;
        }
        norm = Math.sqrt(norm);
        if (norm == 0.0)
        {
            return;
        }
        for (int i = 0; i < vector.length; i++)
        {
            vector[i] = (float) (vector[i] / norm);
        }
    }

    private boolean hasText(String value)
    {
        return value != null && !value.isBlank();
    }

    private String nullToEmpty(String value)
    {
        return value == null ? "" : value;
    }

    private boolean isFatalJvmError(Throwable t)
    {
        return t instanceof VirtualMachineError || t instanceof ThreadDeath;
    }

    private record IndexSnapshot(List<VectorEntry> entries, long refreshedAt) {}

    private record VectorEntry(ChunkSnapshot chunk, float[] vector, String searchText) {}

    private record ChunkSnapshot(Long id, String title, String subject, String gradeLevel,
                                 String sourceType, String sourceName, String sourceUrl,
                                 String chunkText, Integer chunkIndex, String tags, String trustLevel,
                                 String contentHash, String enabled, Long createTime, Long updateTime,
                                 String createBy, String updateBy, String remark, String searchValue)
    {
        private static ChunkSnapshot from(EduKnowledgeChunk chunk)
        {
            return new ChunkSnapshot(chunk.getId(), chunk.getTitle(), chunk.getSubject(), chunk.getGradeLevel(),
                    chunk.getSourceType(), chunk.getSourceName(), chunk.getSourceUrl(), chunk.getChunkText(),
                    chunk.getChunkIndex(), chunk.getTags(), chunk.getTrustLevel(), chunk.getContentHash(),
                    chunk.getEnabled(), chunk.getCreateTime() == null ? null : chunk.getCreateTime().getTime(),
                    chunk.getUpdateTime() == null ? null : chunk.getUpdateTime().getTime(),
                    chunk.getCreateBy(), chunk.getUpdateBy(), chunk.getRemark(), chunk.getSearchValue());
        }

        private EduKnowledgeChunk toChunk()
        {
            EduKnowledgeChunk chunk = new EduKnowledgeChunk();
            chunk.setId(id);
            chunk.setTitle(title);
            chunk.setSubject(subject);
            chunk.setGradeLevel(gradeLevel);
            chunk.setSourceType(sourceType);
            chunk.setSourceName(sourceName);
            chunk.setSourceUrl(sourceUrl);
            chunk.setChunkText(chunkText);
            chunk.setChunkIndex(chunkIndex);
            chunk.setTags(tags);
            chunk.setTrustLevel(trustLevel);
            chunk.setContentHash(contentHash);
            chunk.setEnabled(enabled);
            chunk.setCreateTime(createTime == null ? null : new Date(createTime));
            chunk.setUpdateTime(updateTime == null ? null : new Date(updateTime));
            chunk.setCreateBy(createBy);
            chunk.setUpdateBy(updateBy);
            chunk.setRemark(remark);
            chunk.setSearchValue(searchValue);
            return chunk;
        }
    }

    public record SearchHit(EduKnowledgeChunk chunk, double score, String mode) {}
}
