package com.ruoyi.system.ai.tool;

import com.ruoyi.system.domain.QuizQuestion;
import com.ruoyi.system.mapper.QuizQuestionMapper;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Quiz tool: persist exercises in quiz_question.
 *
 * @author edu-agent
 */
@Component
public class QuizTool {

    private static final Logger log = LoggerFactory.getLogger(QuizTool.class);

    @Autowired
    private QuizQuestionMapper quizQuestionMapper;

    /**
     * Batch-save generated questions to quiz_question.
     *
     * Tolerate JSON wrapped in ```json ... ``` fences when extracting the response.
     *
     * @param questionsJson Question list returned by the LLM as a JSON array
     * @return Number successfully saved
     */
    public int saveQuestions(String questionsJson) {
        return saveQuestionsAndReturnIds(questionsJson).size();
    }

    /**
     * Batch-save questions and return their IDs.
     *
     * Keep IDs in local variables to avoid concurrent request interference in the singleton Spring bean.
     */
    public List<Long> saveQuestionsAndReturnIds(String questionsJson) {
        List<Long> savedIds = new ArrayList<>();
        if (questionsJson == null || questionsJson.isBlank()) {
            return savedIds;
        }
        // Tolerant extraction: remove Markdown code fences.
        String cleaned = questionsJson.trim();
        if (cleaned.startsWith("```")) {
            int start = cleaned.indexOf("\n") + 1;
            int end = cleaned.lastIndexOf("```");
            if (start > 0 && end > start) {
                cleaned = cleaned.substring(start, end).trim();
            }
        }
        // Extract the JSON array from the first [ through the last ].
        int arrStart = cleaned.indexOf('[');
        int arrEnd = cleaned.lastIndexOf(']');
        if (arrStart >= 0 && arrEnd > arrStart) {
            cleaned = cleaned.substring(arrStart, arrEnd + 1);
        }

        try {
            JSONArray arr = JSON.parseArray(cleaned);
            if (arr == null || arr.isEmpty()) {
                log.warn("Question JSON parsed as an empty array");
                return savedIds;
            }
            for (Object obj : arr) {
                JSONObject qj = (JSONObject) obj;
                // Skip questions missing required fields.
                if (!qj.containsKey("stem") || !qj.containsKey("answer")) {
                    log.debug("Skipping incomplete question: {}", qj);
                    continue;
                }
                QuizQuestion q = new QuizQuestion();
                q.setQuestionType(qj.getString("type"));
                q.setStem(qj.getString("stem"));
                // options is a JSON array; store the JSON string directly.
                Object opts = qj.get("options");
                if (opts instanceof JSONArray) {
                    q.setOptions(((JSONArray) opts).toJSONString());
                } else if (opts != null) {
                    q.setOptions(opts.toString());
                }
                q.setAnswer(qj.getString("answer"));
                q.setExplanation(qj.getString("explanation"));
                q.setDifficulty(qj.getString("difficulty"));
                // knowledgePoints is a JSON array; store the JSON string directly.
                Object kps = qj.get("knowledgePoints");
                if (kps instanceof JSONArray) {
                    q.setKnowledgePoints(((JSONArray) kps).toJSONString());
                } else if (kps != null) {
                    q.setKnowledgePoints(kps.toString());
                }
                q.setSource("AI_GENERATED");
                q.setStatus("0");
                q.setCreateBy("AI");
                quizQuestionMapper.insertQuestion(q);
                savedIds.add(q.getId());  // insertQuestion uses useGeneratedKeys to populate the ID automatically.
            }
            log.info("Questions saved: count={}, ids={}", savedIds.size(), savedIds);
            return savedIds;
        } catch (Exception e) {
            log.warn("Question JSON parsing failed: {}", e.getMessage());
            return savedIds;
        }
    }

    /**
     * Query existing questions by difficulty.
     *
     * @param knowledgePoints Knowledge point (simple matching in the current version)
     * @param difficulty      Difficulty: easy/medium/hard (null=unrestricted)
     * @param limit           Maximum number of results
     * @return JSON array string
     */
    public String findQuestions(String knowledgePoints, String difficulty, int limit) {
        var list = quizQuestionMapper.selectByDifficulty(difficulty, limit);
        return JSON.toJSONString(list);
    }

    /**
     * Get comma-separated question IDs from the latest saveQuestions call.
     * Returned by QuizGenAgent.persist() for navigation when a resource card is clicked.
     */
    public String getLastSavedIds() {
        log.warn("getLastSavedIds Deprecated: use saveQuestionsAndReturnIds to avoid concurrent request interference");
        return "";
    }
}
