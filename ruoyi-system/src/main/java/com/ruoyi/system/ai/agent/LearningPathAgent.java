package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.support.AiFailureMessages;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Learning path agent: generates a personalized path from profiles, questions, resources, and review results.
 *
 * @author edu-agent
 */
@Component
public class LearningPathAgent implements EduAgent {

    private static final Logger log = LoggerFactory.getLogger(LearningPathAgent.class);

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private com.ruoyi.system.ai.tool.ResourceTool resourceTool;

    @Value("${edu.ai.learning-path.llm-enabled:true}")
    private boolean llmPathEnabled;

    @Override public String agentName() { return "learningPath"; }
    @Override public String displayName() { return "Learning Path Agent"; }
    @Override public String agentRole() { return "Organize resources into a staged learning path with objectives, durations, practice, and mastery criteria"; }
    @Override public String[] capabilities() { return new String[]{"LLM path planning", "Resource orchestration", "Mastery criteria", "Personalized recommendations"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "EducationState", "ResourceTool"}; }

    public Map<String, Object> plan(EducationState state,
                                    List<Map<String, Object>> resources,
                                    List<Map<String, Object>> reviews) {
        List<Map<String, Object>> usableResources = filterUsable(resources, reviews);
        List<Map<String, Object>> ordered = orderResources(usableResources);

        Map<String, Object> path = null;
        if (llmPathEnabled) {
            try {
                path = planByLlm(state, ordered, reviews);
            } catch (Exception e) {
                log.warn("LearningPathAgent LLM path planning failed; using rule-based fallback: {}", e.getMessage());
            }
        }
        if (path == null) {
            path = planByRules(state, ordered, reviews);
        }

        String content = renderPathContent(path);
        try {
            Long id = resourceTool.saveResource(
                    extractTopic(state) + " - Personalized learning path",
                    content,
                    "article",
                    "Learning path,learning_path",
                    state.userId());
            path.put("persistedId", "learning_path:" + id);
        } catch (Exception e) {
            path.put("persistedId", "");
            path.put("persistError", AiFailureMessages.AI_UNAVAILABLE);
        }
        return path;
    }

    private String renderPathContent(Map<String, Object> path) {
        StringBuilder content = new StringBuilder();
        appendField(content, "Topic", path.get("topic"));
        appendField(content, "Learning objectives", path.get("goal"));
        appendField(content, "Profile evidence", path.get("profileBasis"));
        appendField(content, "Estimated duration", path.get("totalEstimatedTime"));

        Object stagesValue = path.get("stages");
        if (stagesValue instanceof List<?> stages && !stages.isEmpty()) {
            content.append("\nLearning stages:\n");
            int index = 1;
            for (Object value : stages) {
                if (!(value instanceof Map<?, ?> stage)) continue;
                Object order = stage.get("order");
                Object name = stage.get("stageName");
                content.append(order == null ? index : order).append(". ")
                        .append(name == null ? "Learning stage " + index : name).append('\n');
                appendField(content, "Objective", stage.get("objective"));
                appendField(content, "practice", stage.get("practice"));
                appendField(content, "Mastery criteria", stage.get("masteryCriteria"));
                appendField(content, "Recommendation reason", stage.get("recommendReason"));
                index++;
            }
        }

        Object rubric = path.get("masteryRubric");
        if (rubric instanceof List<?> items && !items.isEmpty()) {
            content.append("\nMastery criteria：");
            content.append(items.stream().map(String::valueOf).filter(item -> !item.isBlank()).reduce((left, right) -> left + "；" + right).orElse(""));
            content.append('\n');
        }
        return content.toString().trim();
    }

    private void appendField(StringBuilder content, String label, Object value) {
        if (value != null && !String.valueOf(value).isBlank()) {
            content.append(label).append('：').append(value).append('\n');
        }
    }

    private Map<String, Object> planByLlm(EducationState state,
                                          List<Map<String, Object>> ordered,
                                          List<Map<String, Object>> reviews) {
        String output = chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(buildLlmSystemPrompt()),
                dev.langchain4j.data.message.UserMessage.from(buildLlmUserPrompt(state, ordered, reviews))
        )).aiMessage().text();
        com.alibaba.fastjson2.JSONObject json = AgentJsonSupport.parseFirstObject(output);
        List<Map<String, Object>> stages = normalizeStages(json.get("stages"), ordered, state);
        if (stages.isEmpty()) {
            throw new IllegalArgumentException("LLM learning path has no valid stages");
        }

        Map<String, Object> path = new LinkedHashMap<>();
        path.put("agentName", agentName());
        path.put("displayName", displayName());
        path.put("topic", firstNonBlank(json.getString("topic"), extractTopic(state)));
        path.put("goal", firstNonBlank(json.getString("goal"), inferGoal(state)));
        path.put("profileBasis", firstNonBlank(json.getString("profileBasis"), profileBasis(state.profileJson())));
        path.put("totalEstimatedTime", firstNonBlank(json.getString("totalEstimatedTime"), estimateTotalTime(ordered)));
        path.put("stages", stages);
        List<String> rubric = AgentJsonSupport.stringList(json.get("masteryRubric"));
        path.put("masteryRubric", rubric.isEmpty() ? defaultMasteryRubric() : rubric);
        Object reviewDependency = json.get("reviewDependency");
        path.put("reviewDependency", reviewDependency != null ? reviewDependency : summarizeReview(reviews));
        path.put("planningMode", "llm");
        path.put("planningRationale", firstNonBlank(json.getString("planningRationale"), ""));
        return path;
    }

    private String buildLlmSystemPrompt() {
        return """
            You are LearningPathAgent in an educational multi-agent system. Dynamically plan a learning path using the student profile, reviewed resources, and quality feedback.
            Write learner-facing prose in Simplified Chinese unless the user explicitly requests another language. Preserve the specified JSON keys and identifiers.
            Do not mechanically apply a fixed template. Determine the number and order of stages from resource quality, profile, weak points, cognitive style, goals, and resource availability.

            Output only a JSON object, without Markdown. Use these fixed fields:
            {
              "topic": "Learning topic",
              "goal": "Personalized learning goal",
              "profileBasis": "Profile evidence used",
              "totalEstimatedTime": "Total estimated time",
              "planningRationale": "Path design rationale",
              "stages": [{
                "order": 1,
                "stageName": "Stage name",
                "objective": "Stage objective",
                "resourceRef": {"agentName":"...","resourceType":"...","displayName":"...","persistedId":"...","quality":0.8},
                "estimatedTime": "Estimated time",
                "practice": "Stage practice or action",
                "masteryCriteria": "Mastery criteria",
                "recommendReason": "Why this student should study this now"
              }],
              "masteryRubric": ["Overall mastery criteria"],
              "reviewDependency": {"reviewedCount":0,"passedCount":0,"usedOnlyPassedResources":true}
            }
            Reference resources only by persistedId values in the input; do not invent references.
            """;
    }

    private String buildLlmUserPrompt(EducationState state,
                                      List<Map<String, Object>> ordered,
                                      List<Map<String, Object>> reviews) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("userMessage", state.userMessage());
        input.put("entities", state.entitiesJson());
        input.put("profile", state.profileJson());
        input.put("resources", AgentJsonSupport.compactResources(ordered, 1200));
        input.put("reviews", reviews == null ? List.of() : reviews);
        return "Generate a dynamic personalized learning path, outputting strict JSON：\n"
                + com.alibaba.fastjson2.JSON.toJSONString(input);
    }

    private Map<String, Object> planByRules(EducationState state,
                                            List<Map<String, Object>> ordered,
                                            List<Map<String, Object>> reviews) {
        Map<String, Object> path = new LinkedHashMap<>();
        path.put("agentName", agentName());
        path.put("displayName", displayName());
        path.put("topic", extractTopic(state));
        path.put("goal", inferGoal(state));
        path.put("profileBasis", profileBasis(state.profileJson()));
        path.put("totalEstimatedTime", estimateTotalTime(ordered));
        path.put("stages", buildStages(state, ordered));
        path.put("masteryRubric", defaultMasteryRubric());
        path.put("reviewDependency", summarizeReview(reviews));
        path.put("planningMode", "rule_fallback");
        return path;
    }

    private List<Map<String, Object>> normalizeStages(Object rawStages,
                                                      List<Map<String, Object>> ordered,
                                                      EducationState state) {
        List<Map<String, Object>> stages = AgentJsonSupport.mapList(rawStages);
        Map<String, Map<String, Object>> resourceById = new HashMap<>();
        for (Map<String, Object> resource : ordered) {
            String id = stringValue(resource.get("persistedId"));
            if (!id.isBlank()) {
                resourceById.put(id, resource);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        int index = 1;
        for (Map<String, Object> stage : stages) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("order", numberAsInt(stage.get("order"), index));
            item.put("stageName", firstNonBlank(stringValue(stage.get("stageName")), "Learning stage " + index));
            item.put("objective", firstNonBlank(stringValue(stage.get("objective")), "Complete learning about " + extractTopic(state) + "."));
            item.put("resourceRef", normalizeResourceRef(stage.get("resourceRef"), ordered, resourceById, index - 1));
            item.put("estimatedTime", firstNonBlank(stringValue(stage.get("estimatedTime")), "15-20 minutes"));
            item.put("practice", firstNonBlank(stringValue(stage.get("practice")), "Recall the material in your own words after completing the resource"));
            item.put("masteryCriteria", firstNonBlank(stringValue(stage.get("masteryCriteria")), "Explain in your own words and answer a follow-up question"));
            item.put("recommendReason", firstNonBlank(stringValue(stage.get("recommendReason")), "Recommended based on the profile, resource quality, and learning sequence"));
            result.add(item);
            index++;
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> normalizeResourceRef(Object rawRef,
                                                     List<Map<String, Object>> ordered,
                                                     Map<String, Map<String, Object>> resourceById,
                                                     int index) {
        if (rawRef instanceof Map<?, ?> rawMap) {
            Map<String, Object> ref = new LinkedHashMap<>((Map<String, Object>) rawMap);
            String id = stringValue(ref.get("persistedId"));
            if (!id.isBlank() && resourceById.containsKey(id)) {
                return resourceRef(resourceById.get(id));
            }
        }
        if (index >= 0 && index < ordered.size()) {
            return resourceRef(ordered.get(index));
        }
        return Map.of("agentName", "textReply", "resourceType", "text", "displayName", "Text Q&A");
    }

    private List<String> defaultMasteryRubric() {
        return List.of(
                "Explain core concepts in your own words",
                "Complete at least 80% of the exercises and explain the causes of mistakes",
                "Apply the concepts to a small example or a real task",
                "Recall the knowledge structure using the mind map");
    }

    private List<Map<String, Object>> filterUsable(List<Map<String, Object>> resources,
                                                   List<Map<String, Object>> reviews) {
        if (resources == null) return List.of();
        Map<String, Boolean> passMap = new LinkedHashMap<>();
        if (reviews != null) {
            for (Map<String, Object> review : reviews) {
                passMap.put(key(review), Boolean.TRUE.equals(review.get("passed")));
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> resource : resources) {
            if (!Boolean.TRUE.equals(resource.get("success"))) continue;
            Boolean passed = passMap.get(key(resource));
            if (passed == null || passed) {
                result.add(resource);
            }
        }
        if (result.isEmpty()) {
            for (Map<String, Object> resource : resources) {
                if (Boolean.TRUE.equals(resource.get("success"))) result.add(resource);
            }
        }
        return result;
    }

    private List<Map<String, Object>> orderResources(List<Map<String, Object>> resources) {
        List<Map<String, Object>> ordered = new ArrayList<>(resources);
        ordered.sort(Comparator.comparingInt(r -> priority(stringValue(r.get("resourceType")))));
        return ordered;
    }

    private List<Map<String, Object>> buildStages(EducationState state, List<Map<String, Object>> ordered) {
        List<Map<String, Object>> stages = new ArrayList<>();
        int index = 1;
        for (Map<String, Object> resource : ordered) {
            String type = stringValue(resource.get("resourceType"));
            Map<String, Object> stage = new LinkedHashMap<>();
            stage.put("order", index);
            stage.put("stageName", stageName(type, index));
            stage.put("objective", objective(type, extractTopic(state)));
            stage.put("resourceRef", resourceRef(resource));
            stage.put("estimatedTime", estimatedTime(type));
            stage.put("practice", practice(type));
            stage.put("masteryCriteria", masteryCriteria(type));
            stage.put("recommendReason", recommendReason(state.profileJson(), type));
            stages.add(stage);
            index++;
        }
        if (stages.isEmpty()) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("order", 1);
            fallback.put("stageName", "Diagnosis and Q&A");
            fallback.put("objective", "Clarify the current question before adding resources");
            fallback.put("resourceRef", Map.of("agentName", "textReply", "resourceType", "text", "displayName", "Text Q&A"));
            fallback.put("estimatedTime", "10-15 minutes");
            fallback.put("practice", "Recall three key points from this response");
            fallback.put("masteryCriteria", "Ask a more specific follow-up learning question");
            fallback.put("recommendReason", "Available resources are insufficient; start with conversational learning");
            stages.add(fallback);
        }
        return stages;
    }

    private Map<String, Object> resourceRef(Map<String, Object> resource) {
        Map<String, Object> ref = new LinkedHashMap<>();
        ref.put("agentName", resource.get("agentName"));
        ref.put("resourceType", resource.get("resourceType"));
        ref.put("displayName", resource.get("displayName"));
        ref.put("persistedId", resource.get("persistedId"));
        ref.put("quality", resource.get("quality"));
        return ref;
    }

    private int priority(String type) {
        return switch (type) {
            case "document" -> 10;
            case "mindmap" -> 20;
            case "animation" -> 30;
            case "code" -> 40;
            case "quiz" -> 50;
            case "reading" -> 60;
            default -> 90;
        };
    }

    private String stageName(String type, int index) {
        return switch (type) {
            case "document" -> "Building concepts";
            case "mindmap" -> "Structuring knowledge";
            case "animation" -> "Dynamic understanding";
            case "code" -> "Practical application";
            case "quiz" -> "Diagnostic practice";
            case "reading" -> "Further study";
            default -> "Learning stage " + index;
        };
    }

    private String objective(String type, String topic) {
        return switch (type) {
            case "document" -> "Systematically understand " + topic + ": core concepts and common misconceptions";
            case "mindmap" -> "Build an understanding of " + topic + ": knowledge structure and conceptual relationships";
            case "animation" -> "Understand abstract mechanisms through dynamic processes";
            case "code" -> "Apply concepts to runnable examples and practical tasks";
            case "quiz" -> "Use exercises to identify weak points and correct mistakes";
            case "reading" -> "Add authoritative sources and advanced perspectives";
            default -> "Complete the corresponding learning resource";
        };
    }

    private String estimatedTime(String type) {
        return switch (type) {
            case "document" -> "20-30 minutes";
            case "mindmap" -> "10-15 minutes";
            case "animation" -> "8-12 minutes";
            case "code" -> "30-45 minutes";
            case "quiz" -> "20-25 minutes";
            case "reading" -> "30-60 minutes";
            default -> "15-20 minutes";
        };
    }

    private String practice(String type) {
        return switch (type) {
            case "document" -> "Write five key notes and one example";
            case "mindmap" -> "Hide the mind map and draw the knowledge structure from memory";
            case "animation" -> "Pause the animation and explain the concept illustrated by each shot";
            case "code" -> "Change one parameter or scenario and observe the output";
            case "quiz" -> "Complete the questions and add the causes of mistakes to the weak points";
            case "reading" -> "Record three new insights in reading order";
            default -> "Recall the material in your own words after completing the resource";
        };
    }

    private String masteryCriteria(String type) {
        return switch (type) {
            case "quiz" -> "Achieve at least 80% accuracy and explain the causes of mistakes";
            case "code" -> "Reproduce the code independently and explain key design trade-offs";
            case "mindmap" -> "Recall the first- and second-level structure without reference material";
            case "animation" -> "Describe the dynamic process as a sequence of steps";
            default -> "Explain in your own words and answer a follow-up question";
        };
    }

    private String recommendReason(String profileJson, String type) {
        if (profileJson != null && (profileJson.toLowerCase(java.util.Locale.ROOT).contains("visual") || profileJson.contains("\u89c6\u89c9"))
                && ("mindmap".equals(type) || "animation".equals(type))) {
            return "Matches a visual cognitive preference";
        }
        if (profileJson != null && profileJson.contains("weakPoints") && "quiz".equals(type)) {
            return "Use for practice-based diagnosis of weak points";
        }
        if ("reading".equals(type)) {
            return "Use for authoritative sources and related reading";
        }
        return "Recommended sequence: understand, structure, practice, then assess";
    }

    private String inferGoal(EducationState state) {
        String profile = state.profileJson();
        if (profile != null && profile.contains("learningGoal")) {
            return "Address the current question in line with the profile's learning goal: " + state.userMessage();
        }
        return "Master the relevant knowledge through a learning cycle of practice and review";
    }

    private String profileBasis(String profileJson) {
        if (profileJson == null || profileJson.isBlank() || "{}".equals(profileJson)) {
            return "No stable profile is available; use a general learning sequence";
        }
        List<String> basis = new ArrayList<>();
        if (profileJson.contains("knowledgeLevel")) basis.add("Knowledge level");
        if (profileJson.contains("cognitiveStyle")) basis.add("Cognitive style");
        if (profileJson.contains("weakPoints")) basis.add("Weak points");
        if (profileJson.contains("preferredResourceType")) basis.add("Resource preference");
        return basis.isEmpty() ? "Few profile fields are available; infer from the current question" : String.join(", ", basis);
    }

    private String estimateTotalTime(List<Map<String, Object>> ordered) {
        int minutes = 0;
        for (Map<String, Object> resource : ordered) {
            String type = stringValue(resource.get("resourceType"));
            minutes += switch (type) {
                case "document" -> 25;
                case "mindmap" -> 12;
                case "animation" -> 10;
                case "code" -> 40;
                case "quiz" -> 25;
                case "reading" -> 45;
                default -> 20;
            };
        }
        if (minutes == 0) minutes = 15;
        return minutes + " minutes";
    }

    private Map<String, Object> summarizeReview(List<Map<String, Object>> reviews) {
        int passed = 0;
        int total = reviews == null ? 0 : reviews.size();
        if (reviews != null) {
            for (Map<String, Object> review : reviews) {
                if (Boolean.TRUE.equals(review.get("passed"))) passed++;
            }
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("reviewedCount", total);
        summary.put("passedCount", passed);
        summary.put("usedOnlyPassedResources", total > 0 && passed > 0);
        return summary;
    }

    private String extractTopic(EducationState state) {
        try {
            String topic = com.alibaba.fastjson2.JSON.parseObject(state.entitiesJson()).getString("topic");
            if (topic != null && !topic.isBlank()) return topic;
        } catch (Exception ignored) {}
        return state.userMessage();
    }

    private String key(Map<String, Object> map) {
        return stringValue(map.get("agentName")) + "|" + stringValue(map.get("persistedId"));
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : (second == null ? "" : second);
    }

    private int numberAsInt(Object value, int fallback) {
        if (value instanceof Number number) return number.intValue();
        try {
            return value == null ? fallback : Integer.parseInt(String.valueOf(value));
        } catch (Exception e) {
            return fallback;
        }
    }
}
