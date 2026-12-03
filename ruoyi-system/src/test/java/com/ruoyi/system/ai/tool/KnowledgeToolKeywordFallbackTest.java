package com.ruoyi.system.ai.tool;

import com.ruoyi.system.domain.EduKnowledgeChunk;
import com.ruoyi.system.mapper.EduKnowledgeChunkMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KnowledgeToolKeywordFallbackTest
{
    @Test
    void chineseBinaryTreeQueryFindsEnglishSeedWithoutVectorSearch() throws Exception
    {
        assertTranslatedConcept("\u8bf7\u8bb2\u89e3\u4e8c\u53c9\u6811", "\u4e8c\u53c9\u6811", "Binary Tree Fundamentals");
    }

    @Test
    void chineseBubbleSortQueryFindsEnglishSeedWithoutVectorSearch() throws Exception
    {
        assertTranslatedConcept("\u5192\u6ce1\u6392\u5e8f\u7684\u65f6\u95f4\u590d\u6742\u5ea6\u662f\u591a\u5c11", "\u5192\u6ce1\u6392\u5e8f", "Bubble Sort: Complexity and Optimization");
    }

    @Test
    void chinesePointerQueryFindsEnglishSeedWithoutVectorSearch() throws Exception
    {
        assertTranslatedConcept("\u89e3\u91ca\u6307\u9488\u7684\u5e38\u89c1\u98ce\u9669", "\u6307\u9488", "Common C Pointer Risks");
    }

    @Test
    void chineseMachineLearningQueryFindsEnglishSeedWithoutVectorSearch() throws Exception
    {
        assertTranslatedConcept("\u673a\u5668\u5b66\u4e60\u7684\u57fa\u672c\u6d41\u7a0b\u662f\u4ec0\u4e48", "\u673a\u5668\u5b66\u4e60", "Machine Learning Workflow");
    }

    @ParameterizedTest
    @MethodSource("translatedSeedSubtopics")
    void chineseSubtopicQueryFindsEnglishSeedAcrossSearchableFields(
            String term, String title, String subject, String tags, String body) throws Exception
    {
        Fixture fixture = fixture(title, subject, tags, body);
        assertEquals(List.of(fixture.chunk), fixture.tool.search(term, 3),
                "Original seed keyword must still retrieve translated knowledge: " + term);
        assertTrue(fixture.mapper.keywords.contains(term),
                "Alias expansion must preserve the original keyword");
    }

    private static Stream<Arguments> translatedSeedSubtopics()
    {
        return Stream.of(
                Arguments.of("C\u8bed\u8a00", "C Pointer Fundamentals", "C Programming",
                        "C,pointers,address-of,dereference,NULL,memory address", "A pointer stores a memory address."),
                Arguments.of("\u6570\u7ec4", "Common C Pointer Risks", "C Programming",
                        "C,pointers,malloc,free", "Common pointer risks include out-of-bounds array access."),
                Arguments.of("\u6392\u5e8f", "Bubble Sort: Core Idea", "Algorithms",
                        "bubble sort,sorting,algorithms,nested loops", "Compare adjacent elements."),
                Arguments.of("\u7b97\u6cd5", "Bubble Sort: Core Idea", "Algorithms",
                        "bubble sort,sorting,nested loops", "Compare adjacent elements."),
                Arguments.of("\u6570\u636e\u5e93", "SQL Query Fundamentals", "Databases",
                        "SQL,SELECT,WHERE,GROUP BY,HAVING", "WHERE filters rows before grouping."),
                Arguments.of("\u56de\u5f52", "Machine Learning Workflow", "Machine Learning",
                        "machine learning,feature engineering", "Common tasks include classification and regression."),
                Arguments.of("\u5206\u7c7b", "Machine Learning Workflow", "Machine Learning",
                        "machine learning,feature engineering", "Common tasks include classification and regression."),
                Arguments.of("\u76d1\u7763\u5b66\u4e60", "Machine Learning Workflow", "Machine Learning",
                        "machine learning,supervised learning,classification,regression,feature engineering,model evaluation",
                        "Classification models can be evaluated using accuracy, precision, and recall.")
        );
    }

    @Test
    void englishQueryRetainsExistingKeywordBehavior() throws Exception
    {
        Fixture fixture = fixture("Binary Tree Fundamentals");
        assertEquals(List.of(fixture.chunk), fixture.tool.search("binary tree", 3));
        assertEquals(List.of("binary", "tree"), fixture.mapper.keywords);
        assertEquals(3, fixture.mapper.limit);
    }

    @Test
    void blankQueriesReturnNoResultsWithoutCallingTheMapper() throws Exception
    {
        Fixture fixture = fixture("Binary Tree Fundamentals");
        assertTrue(fixture.tool.search(null, 3).isEmpty());
        assertTrue(fixture.tool.search("", 3).isEmpty());
        assertTrue(fixture.tool.search(" \t\n ", 3).isEmpty());
        assertEquals(0, fixture.mapper.calls);
    }

    public static void main(String[] args) throws Exception
    {
        KnowledgeToolKeywordFallbackTest test = new KnowledgeToolKeywordFallbackTest();
        test.chineseBinaryTreeQueryFindsEnglishSeedWithoutVectorSearch();
        test.chineseBubbleSortQueryFindsEnglishSeedWithoutVectorSearch();
        test.chinesePointerQueryFindsEnglishSeedWithoutVectorSearch();
        test.chineseMachineLearningQueryFindsEnglishSeedWithoutVectorSearch();
        for (Arguments row : translatedSeedSubtopics().toList())
        {
            Object[] values = row.get();
            test.chineseSubtopicQueryFindsEnglishSeedAcrossSearchableFields(
                    (String) values[0], (String) values[1], (String) values[2], (String) values[3], (String) values[4]);
        }
        test.englishQueryRetainsExistingKeywordBehavior();
        test.blankQueriesReturnNoResultsWithoutCallingTheMapper();
        System.out.println("KnowledgeTool keyword fallback: 14 scenarios passed");
    }

    private static void assertTranslatedConcept(String query, String originalTerm, String title) throws Exception
    {
        Fixture fixture = fixture(title);
        assertEquals(List.of(fixture.chunk), fixture.tool.search(query, 3),
                "Chinese concept query should retrieve the English knowledge seed");
        assertTrue(fixture.mapper.keywords.contains(originalTerm),
                "Alias expansion must preserve original Chinese keywords for existing knowledge");
    }

    private static Fixture fixture(String title) throws Exception
    {
        return fixture(title, "", "", "Trusted reference material.");
    }

    private static Fixture fixture(String title, String subject, String tags, String body) throws Exception
    {
        EduKnowledgeChunk chunk = new EduKnowledgeChunk();
        chunk.setId(1L);
        chunk.setTitle(title);
        chunk.setSubject(subject);
        chunk.setTags(tags);
        chunk.setChunkText(body);
        chunk.setEnabled("0");
        EnglishSeedMapper mapper = new EnglishSeedMapper(chunk);
        KnowledgeTool tool = new KnowledgeTool();
        Field field = KnowledgeTool.class.getDeclaredField("knowledgeChunkMapper");
        field.setAccessible(true);
        field.set(tool, mapper);
        return new Fixture(tool, mapper, chunk);
    }

    private record Fixture(KnowledgeTool tool, EnglishSeedMapper mapper, EduKnowledgeChunk chunk) {}

    private static final class EnglishSeedMapper implements EduKnowledgeChunkMapper
    {
        private final EduKnowledgeChunk chunk;
        private List<String> keywords = List.of();
        private int limit;
        private int calls;

        private EnglishSeedMapper(EduKnowledgeChunk chunk)
        {
            this.chunk = chunk;
        }

        @Override
        public List<EduKnowledgeChunk> searchKnowledgeChunks(List<String> keywords, Integer limit)
        {
            this.keywords = new ArrayList<>(keywords);
            this.limit = limit;
            calls++;
            List<String> searchableFields = List.of(chunk.getTitle(), chunk.getSubject(),
                    chunk.getTags(), chunk.getChunkText());
            return keywords.stream().anyMatch(keyword -> searchableFields.stream()
                    .anyMatch(value -> value.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT))))
                    ? List.of(chunk) : List.of();
        }

        @Override public List<EduKnowledgeChunk> selectKnowledgeChunkList(EduKnowledgeChunk value) { return List.of(); }
        @Override public List<EduKnowledgeChunk> selectEnabledKnowledgeChunks(Integer limit) { return List.of(); }
        @Override public int insertKnowledgeChunk(EduKnowledgeChunk value) { return 0; }
    }
}
