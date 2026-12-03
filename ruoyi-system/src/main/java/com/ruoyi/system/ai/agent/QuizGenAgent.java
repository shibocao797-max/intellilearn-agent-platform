package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Quiz generation agent: creates multiple-choice, fill-in-the-blank, short-answer, and coding questions.
 *
 * @author edu-agent
 */
@Component
public class QuizGenAgent implements ResourceGenAgent {

    private static final Logger log = LoggerFactory.getLogger(QuizGenAgent.class);

    @Autowired
    private ChatModel chatModel;  // DeepSeek-V4

    @Autowired
    private com.ruoyi.system.ai.tool.QuizTool quizTool;

    @Override public String agentName() { return "quizGen"; }
    @Override public String resourceType() { return "quiz"; }
    @Override public String displayName() { return "Exercises"; }
    @Override public String agentRole() { return "Generate varied exercises (multiple choice, fill-in-the-blank, short answer, and code) adapted to weak points"; }
    @Override public String[] capabilities() { return new String[]{"Question generation", "Difficulty adaptation", "Answer explanation", "Weak-point coverage"}; }
    @Override public String[] tools() { return new String[]{"ChatModel"}; }

    @Override
    public boolean shouldGenerate(EducationState state) {
        // Practice suits most learning scenarios.
        return true;
    }

    @Override
    public String buildSystemPrompt(EducationState state) {
        String weakPoints = extractWeakPoints(state);
        String level = extractKnowledgeLevel(state);
        return String.format("""
            You are an expert quiz designer. Create questions based on the learner's knowledge level and weak points.
            Write question text, options, and explanations in Simplified Chinese unless the user explicitly requests another language.
            Preserve the specified JSON keys, enum values, answer letters, and programming identifiers.

            Output format (strict JSON array, no other text):
            [{
              "type": "single_choice",
              "stem": "Question text",
              "options": ["A. Option A", "B. Option B", "C. Option C", "D. Option D"],
              "answer": "A",
              "explanation": "Explain in detail why A is correct and why the other choices are not",
              "difficulty": "easy",
              "knowledgePoints": ["Concept 1"]
            }]

            Requirements:
            - Focus on the learner's weak topics: %s
            - Match difficulty to the learner's level: %s
            - Use plausible distractors so the correct answer is not obvious
            - Provide detailed, educational explanations
            - Question type ratio: multiple choice:short answer:code = 5:3:2
            """, weakPoints, level);
    }

    @Override
    public String buildUserPrompt(EducationState state) {
        String topic = extractTopic(state);
        return String.format("Generate 10 exercises about %s.", topic);
    }

    @Override
    public String generate(EducationState state) {
        log.info("QuizGenAgent Starting question generation...");
        String systemPrompt = buildSystemPrompt(state);
        String userPrompt = buildUserPrompt(state);

        return chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(systemPrompt),
                dev.langchain4j.data.message.UserMessage.from(userPrompt)
        )).aiMessage().text();
    }

    @Override
    public String persist(EducationState state, String result) {
        List<Long> savedIds = quizTool.saveQuestionsAndReturnIds(result);
        String ids = savedIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        log.info("QuizGenAgent Questions persisted: count={}, ids={}", savedIds.size(), ids);
        return "quiz:" + ids;
    }

    @Override
    public double validate(String result) {
        // Validation: parse as a JSON array and check each question's required fields.
        // Tolerate LLM responses wrapped in ```json...``` or containing extra text.
        try {
            String cleaned = result.trim();
            // Remove Markdown code fences.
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
            var questions = com.alibaba.fastjson2.JSON.parseArray(cleaned);
            if (questions == null || questions.isEmpty()) return 0.0;
            int validCount = 0;
            for (Object q : questions) {
                var qj = (com.alibaba.fastjson2.JSONObject) q;
                if (qj.containsKey("stem") && qj.containsKey("answer")) {
                    validCount++;
                }
            }
            // Accept when at least half the questions are valid.
            return validCount > 0 ? (double) validCount / questions.size() : 0.0;
        } catch (Exception e) {
            log.warn("QuizGenAgent JSON Validation failed: {}", e.getMessage());
            return 0.0;
        }
    }

    // === Helper methods ===
    private String extractTopic(EducationState state) {
        try {
            String entities = state.entitiesJson();
            return com.alibaba.fastjson2.JSON.parseObject(entities).getString("topic");
        } catch (Exception e) { return state.userMessage(); }
    }

    private String extractKnowledgeLevel(EducationState state) {
        String profile = state.profileJson();
        if (profile != null && profile.contains("beginner")) return "Beginner";
        if (profile != null && profile.contains("advanced")) return "Advanced";
        return "Intermediate";
    }

    private String extractWeakPoints(EducationState state) {
        String profile = state.profileJson();
        if (profile != null && profile.contains("weakPoints")) {
            try {
                var json = com.alibaba.fastjson2.JSON.parseObject(profile);
                var dims = json.getJSONObject("dimensions");
                if (dims != null) {
                    var wp = dims.getJSONObject("weakPoints");
                    if (wp != null && wp.getJSONArray("value") != null)
                        return wp.getJSONArray("value").toString();
                }
            } catch (Exception ignored) {}
        }
        return "To be identified";
    }
}
