package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.tool.KnowledgeTool;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Quality-review agent: reviews generated resources for consistency, completeness, and profile fit.
 *
 * @author edu-agent
 */
@Component
public class QualityReviewAgent implements EduAgent {

    private static final Logger log = LoggerFactory.getLogger(QualityReviewAgent.class);

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private KnowledgeTool knowledgeTool;

    @Value("${edu.ai.quality-threshold:${edu.ai.resource.quality-threshold:0.7}}")
    private double qualityThreshold;

    @Value("${edu.ai.review.llm-enabled:true}")
    private boolean llmReviewEnabled;

    @Value("${edu.ai.review.parallelism:3}")
    private int reviewParallelism;

    @Value("${edu.ai.review.timeout-seconds:12}")
    private int reviewTimeoutSeconds;

    @Override public String agentName() { return "qualityReview"; }
    @Override public String displayName() { return "Quality Review Agent"; }
    @Override public String agentRole() { return "Review other agents' outputs for accuracy, completeness, profile fit, and usability"; }
    @Override public String[] capabilities() { return new String[]{"LLM quality scoring", "Factual consistency checks", "Issue identification", "Correction guidance"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "KnowledgeTool", "EducationState", "GeneratedResource"}; }

    public List<Map<String, Object>> review(EducationState state, List<Map<String, Object>> resources) {
        List<Map<String, Object>> reviews = new ArrayList<>();
        if (resources == null || resources.isEmpty()) {
            return reviews;
        }
        int parallelism = Math.max(1, Math.min(reviewParallelism, resources.size()));
        ExecutorService executor = Executors.newFixedThreadPool(parallelism);
        try {
            List<CompletableFuture<Map<String, Object>>> futures = new ArrayList<>();
            for (Map<String, Object> resource : resources) {
                futures.add(CompletableFuture.supplyAsync(() -> reviewOne(state, resource), executor));
            }
            for (int i = 0; i < futures.size(); i++) {
                Map<String, Object> resource = resources.get(i);
                try {
                    reviews.add(futures.get(i).get(Math.max(5, reviewTimeoutSeconds), TimeUnit.SECONDS));
                } catch (Exception e) {
                    futures.get(i).cancel(true);
                    reviews.add(timeoutFallback(state, resource, e));
                }
            }
        } finally {
            executor.shutdownNow();
        }
        return reviews;
    }

    private Map<String, Object> timeoutFallback(EducationState state, Map<String, Object> resource, Exception e) {
        log.warn("QualityReviewAgent Review timed out or failed; using rule-based fallback: agent={}, error={}",
                stringValue(resource.get("agentName")), e.getMessage());
        Map<String, Object> fallback = reviewOneFallback(state, resource);
        @SuppressWarnings("unchecked")
        List<String> issues = (List<String>) fallback.getOrDefault("issues", new ArrayList<String>());
        if (issues instanceof ArrayList<String> mutableIssues) {
            mutableIssues.add("LLM quality review timed out; switched to rule-based fallback review");
        } else {
            List<String> copy = new ArrayList<>(issues);
            copy.add("LLM quality review timed out; switched to rule-based fallback review");
            fallback.put("issues", copy);
        }
        fallback.put("reviewMode", "timeout_rule_fallback");
        fallback.put("evidenceCheck", "LLM review timed out; using a rule-based fallback. Human review of key facts is recommended");
        return fallback;
    }

    private Map<String, Object> reviewOne(EducationState state, Map<String, Object> resource) {
        if (llmReviewEnabled) {
            try {
                return reviewOneByLlm(state, resource);
            } catch (Exception e) {
                log.warn("QualityReviewAgent LLM review failed; using rule-based fallback: agent={}, error={}",
                        stringValue(resource.get("agentName")), e.getMessage());
            }
        }
        return reviewOneFallback(state, resource);
    }

    private Map<String, Object> reviewOneByLlm(EducationState state, Map<String, Object> resource) {
        String output = chatModel.chat(java.util.List.of(
                dev.langchain4j.data.message.SystemMessage.from(buildSystemPrompt()),
                dev.langchain4j.data.message.UserMessage.from(buildUserPrompt(state, resource))
        )).aiMessage().text();
        com.alibaba.fastjson2.JSONObject json = AgentJsonSupport.parseFirstObject(output);

        Map<String, Object> fallback = reviewOneFallback(state, resource);
        Map<String, Object> review = new LinkedHashMap<>();
        String agentName = stringValue(resource.get("agentName"));
        String resourceType = stringValue(resource.get("resourceType"));
        String displayName = stringValue(resource.get("displayName"));
        double score = AgentJsonSupport.clamp(
                AgentJsonSupport.numberValue(json.get("score"), numberValue(fallback.get("score"), 0.0)),
                0.0, 1.0);
        List<String> issues = AgentJsonSupport.stringList(json.get("issues"));
        List<String> suggestions = AgentJsonSupport.stringList(json.get("suggestions"));
        String decision = normalizeDecision(json.getString("decision"), score, issues);
        boolean passed = "PASS".equals(decision) && score >= qualityThreshold && issues.isEmpty();
        if (isAsyncVideoTask(resourceType, resource)) {
            score = Math.max(score, qualityThreshold);
            passed = true;
            issues.clear();
            decision = "PASS";
            suggestions.add("Video generation is asynchronous; retain videoId for subsequent status polling");
        }
        if (!passed && issues.isEmpty()) {
            issues.addAll(AgentJsonSupport.stringList(fallback.get("issues")));
        }
        if (suggestions.isEmpty()) {
            suggestions.addAll(AgentJsonSupport.stringList(fallback.get("suggestions")));
        }
        if (suggestions.isEmpty()) {
            suggestions.add(passed ? "Review passed; proceed to learning-path planning" : "Rewrite the resource to address review issues");
        }

        review.put("agentName", agentName);
        review.put("resourceType", resourceType);
        review.put("displayName", displayName);
        review.put("persistedId", stringValue(resource.get("persistedId")));
        review.put("score", AgentJsonSupport.round2(score));
        review.put("passed", passed);
        review.put("threshold", qualityThreshold);
        review.put("decision", passed ? "PASS" : "REVISE");
        review.put("issues", issues);
        review.put("suggestions", suggestions);
        review.put("profileFit", firstNonBlank(json.getString("profileFit"), stringValue(fallback.get("profileFit"))));
        review.put("hallucinationRisk", firstNonBlank(json.getString("hallucinationRisk"), "unknown"));
        review.put("evidenceCheck", firstNonBlank(json.getString("evidenceCheck"), ""));
        review.put("evidenceUsed", evidenceUsed(state, resource));
        review.put("revisionPrompt", buildRevisionPrompt(json, issues, suggestions, resourceType));
        review.put("reviewMode", "llm");
        return review;
    }

    private boolean isAsyncVideoTask(String resourceType, Map<String, Object> resource) {
        if (!"video".equals(resourceType)) {
            return false;
        }
        String content = stringValue(resource.get("content"));
        return content.contains("\"videoId\"")
                && (content.contains("\"pending\"") || content.contains("\"submitted\""));
    }

    private String buildSystemPrompt() {
        return """
            You are Critic/QualityReviewAgent in an educational multi-agent system, responsible for reviewing other resource agents' outputs.
            Write learner-facing prose in Simplified Chinese unless the user explicitly requests another language. Preserve the specified JSON keys and enum values.
            Strictly assess whether a resource is suitable for direct student use. Do not relax standards to obtain a passing result.

            Review dimensions：
            1. Subject accuracy: check for clear factual, conceptual, or logical errors.
            2. Topic relevance: check alignment with the user's question and extracted topic.
            3. Profile fit: check alignment with knowledge level, cognitive style, weak points, goals, and resource preferences.
            4. Structural usability: check suitability for resource cards and student learning.
            5. Multimodal usability: images require url/b64_json, videos require videoId or videoUrl, and animations must be playable.
            6. Hallucination risk: check whether links, papers, official documentation, code, or answers may be fabricated.
            7. Evidence reliability: check consistency with any supplied knowledge-base excerpts. If none match, apply stricter fact-verification requirements.

            Review boundary: the current resource is one deliverable in a package. Review its own responsibilities, not whether it independently includes every requested resource type.
            document/article only needs an educational document; quiz needs questions and explanations; mindmap needs a knowledge structure; code needs usable code;
            reading only needs further-reading content; image/video/animation need the corresponding media and usable metadata.
            Missing other resources from the package is not by itself a reason to fail this resource. The orchestration layer assesses package completeness separately.

            Output only a JSON object without Markdown or explanatory text. Use these fixed fields:
            {
              "score": 0.0 to 1.0,
              "decision": "PASS" or "REVISE",
              "issues": ["Specific issue"],
              "suggestions": ["Specific revision suggestion"],
              "revisionPrompt": "Specific, actionable rewriting instructions for the original agent",
              "profileFit": "Assessment of profile fit",
              "hallucinationRisk": "low/medium/high",
              "evidenceCheck": "Factual evidence or risk explanation"
            }
            """;
    }

    private String buildUserPrompt(EducationState state, Map<String, Object> resource) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("userMessage", state.userMessage());
        input.put("entities", state.entitiesJson());
        input.put("profile", state.profileJson());
        input.put("qualityThreshold", qualityThreshold);
        input.put("agentName", stringValue(resource.get("agentName")));
        input.put("resourceType", stringValue(resource.get("resourceType")));
        input.put("reviewScope", "Review only this resource's responsibilities and usability; do not require one resource to deliver the entire package");
        input.put("referenceSnippets", knowledgeTool.retrieveForPrompt(
                state.userMessage() + "\n" + state.entitiesJson() + "\n" + trimText(stringValue(resource.get("content")), 1500), 3));
        input.put("resource", AgentJsonSupport.compactResource(resource, 2500));
        return "Review the following resource and output strict JSON：\n"
                + com.alibaba.fastjson2.JSON.toJSONString(input);
    }

    private Map<String, Object> reviewOneFallback(EducationState state, Map<String, Object> resource) {
        String agentName = stringValue(resource.get("agentName"));
        String resourceType = stringValue(resource.get("resourceType"));
        String displayName = stringValue(resource.get("displayName"));
        String content = stringValue(resource.get("content"));
        boolean success = Boolean.TRUE.equals(resource.get("success"));
        double baseQuality = numberValue(resource.get("quality"), success ? 0.5 : 0.0);

        List<String> issues = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        double score = Math.min(1.0, Math.max(0.0, baseQuality));
        if (!success) {
            issues.add("Resource generation failed");
            score = 0.0;
        }
        if (content.isBlank()) {
            issues.add("The content is empty and cannot be used for learning");
            score = Math.min(score, 0.2);
        } else {
            if (content.length() < 120) {
                issues.add("The content is too short and lacks sufficient explanation or practical detail");
                score -= 0.2;
                suggestions.add("Add learning objectives, examples, exercises, or checkpoints");
            }
            if (("image".equals(resourceType) || "video".equals(resourceType)) && content.contains("config_missing")) {
                issues.add("Media generation credentials are not configured; only a placeholder resource was produced");
                score = Math.min(score, 0.45);
                suggestions.add("Configure Agnes media credentials and regenerate the resource");
            }
            if (!containsTopic(content, state.userMessage(), state.entitiesJson())) {
                issues.add("The resource is insufficiently aligned with the user's question");
                score -= 0.15;
                suggestions.add("Rewrite the core sections around the user's current topic");
            }
            if (requiresStructuredOutput(resourceType) && !hasStructuredMarkers(content)) {
                issues.add("The content lacks a clear structure for resource-card summaries");
                score -= 0.15;
                suggestions.add("Add structured sections such as headings, steps, objectives, and checkpoints");
            }
            if ("image".equals(resourceType) && !(content.contains("\"url\"") || content.contains("\"b64_json\""))) {
                issues.add("The image resource lacks a preview URL or Base64 field");
                score -= 0.2;
                suggestions.add("Check the Agnes image API response and populate sourceUrl");
            }
            if ("video".equals(resourceType)) {
                if (!content.contains("\"videoId\"")) {
                    issues.add("The video resource lacks video_id, preventing subsequent result queries");
                    score -= 0.2;
                    suggestions.add("Check the Agnes video task response and save videoId");
                } else if (content.contains("\"pending\"") || content.contains("\"submitted\"")) {
                    score = Math.max(score, qualityThreshold);
                    suggestions.add("Video generation is asynchronous; retain videoId for subsequent status polling");
                }
            }
        }

        if (suggestions.isEmpty()) {
            suggestions.add("Review passed; proceed to learning-path planning");
        }
        score = Math.max(0.0, Math.min(1.0, score));

        Map<String, Object> review = new LinkedHashMap<>();
        review.put("agentName", agentName);
        review.put("resourceType", resourceType);
        review.put("displayName", displayName);
        review.put("persistedId", stringValue(resource.get("persistedId")));
        review.put("score", round(score));
        boolean passed = score >= qualityThreshold && issues.isEmpty();
        review.put("passed", passed);
        review.put("threshold", qualityThreshold);
        review.put("decision", passed ? "PASS" : "REVISE");
        review.put("issues", issues);
        review.put("suggestions", suggestions);
        review.put("profileFit", inferProfileFit(state.profileJson(), resourceType));
        review.put("hallucinationRisk", inferHallucinationRisk(resourceType, content));
        review.put("evidenceCheck", "Rule-based fallback review");
        review.put("evidenceUsed", evidenceUsed(state, resource));
        review.put("revisionPrompt", buildFallbackRevisionPrompt(resourceType, issues, suggestions));
        review.put("reviewMode", "rule_fallback");
        return review;
    }

    private List<Map<String, Object>> evidenceUsed(EducationState state, Map<String, Object> resource) {
        return knowledgeTool.retrieveEvidence(
                state.userMessage() + "\n" + state.entitiesJson() + "\n" + trimText(stringValue(resource.get("content")), 1500),
                3);
    }

    public Map<String, Object> summary(List<Map<String, Object>> reviews) {
        int passed = 0;
        double total = 0.0;
        for (Map<String, Object> review : reviews) {
            if (Boolean.TRUE.equals(review.get("passed"))) passed++;
            total += numberValue(review.get("score"), 0.0);
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("reviewedCount", reviews.size());
        summary.put("passedCount", passed);
        summary.put("averageScore", reviews.isEmpty() ? 0.0 : round(total / reviews.size()));
        summary.put("status", reviews.isEmpty() ? "NO_RESOURCE" : (passed == reviews.size() ? "PASS" : "NEED_ATTENTION"));
        return summary;
    }

    private boolean containsTopic(String content, String message, String entitiesJson) {
        String topic = "";
        try {
            topic = com.alibaba.fastjson2.JSON.parseObject(entitiesJson).getString("topic");
        } catch (Exception ignored) {}
        if (topic != null && !topic.isBlank() && content.contains(topic)) return true;
        if (message == null || message.isBlank()) return true;
        String compact = message.replaceAll("\\s+", "");
        if (compact.length() <= 8) return content.contains(compact);
        return content.contains(compact.substring(0, Math.min(8, compact.length())));
    }

    private boolean requiresStructuredOutput(String resourceType) {
        return !"mindmap".equals(resourceType)
                && !"image".equals(resourceType)
                && !"video".equals(resourceType);
    }

    private boolean hasStructuredMarkers(String content) {
        return content.contains("#") || content.contains("###") || content.contains("1.") || content.contains("- ");
    }

    private String inferProfileFit(String profileJson, String resourceType) {
        if (profileJson == null || profileJson.isBlank()) return "Insufficient profile data; review using general criteria";
        String normalized = profileJson.toLowerCase(Locale.ROOT);
        if (("mindmap".equals(resourceType) || "animation".equals(resourceType)
                || "image".equals(resourceType) || "video".equals(resourceType))
                && (normalized.contains("visual") || normalized.contains("\u89c6\u89c9"))) {
            return "Matches a visual preference";
        }
        if ("quiz".equals(resourceType) && profileJson.contains("weakPoints")) {
            return "Matches the need to practice weak topics";
        }
        if ("code".equals(resourceType) && (normalized.contains("hands-on") || normalized.contains("\u52a8\u624b")
                || normalized.contains("practical") || normalized.contains("\u5b9e\u8df5"))) {
            return "Matches a hands-on practice preference";
        }
        return "General match";
    }

    private String normalizeDecision(String decision, double score, List<String> issues) {
        String value = decision == null ? "" : decision.trim().toUpperCase();
        if ("PASS".equals(value) || "REVISE".equals(value)) return value;
        return score >= qualityThreshold && (issues == null || issues.isEmpty()) ? "PASS" : "REVISE";
    }

    private String inferHallucinationRisk(String resourceType, String content) {
        if ("reading".equals(resourceType) && content != null && content.contains("http")) return "medium";
        if ("quiz".equals(resourceType) || "code".equals(resourceType)) return "medium";
        if (content != null && (content.toLowerCase(Locale.ROOT).contains("unverified") || content.contains("\u5f85\u6838\u9a8c"))) return "medium";
        return "low";
    }

    private String buildRevisionPrompt(com.alibaba.fastjson2.JSONObject json,
                                       List<String> issues,
                                       List<String> suggestions,
                                       String resourceType) {
        String llmPrompt = json.getString("revisionPrompt");
        if (llmPrompt != null && !llmPrompt.isBlank()) return llmPrompt;
        return buildFallbackRevisionPrompt(resourceType, issues, suggestions);
    }

    private String buildFallbackRevisionPrompt(String resourceType, List<String> issues, List<String> suggestions) {
        return "Rewrite this " + resourceType + " resource. Address these issues: " + issues
                + ". Implement these suggestions: " + suggestions
                + ". Preserve the original topic, add structured sections, examples, and checkpoints, and align the content with the student profile.";
    }

    private String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : (second == null ? "" : second);
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private double numberValue(Object value, double fallback) {
        if (value instanceof Number number) return number.doubleValue();
        try {
            return value == null ? fallback : Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return fallback;
        }
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String trimText(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text == null ? "" : text;
        }
        return text.substring(0, maxLength) + "...";
    }
}
