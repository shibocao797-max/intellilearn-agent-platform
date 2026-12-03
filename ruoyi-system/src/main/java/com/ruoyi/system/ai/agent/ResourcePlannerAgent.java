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
 * Resource planning agent: orders and packages generated resources and explains recommendations.
 *
 * @author edu-agent
 */
@Component
public class ResourcePlannerAgent implements EduAgent {

    private static final Logger log = LoggerFactory.getLogger(ResourcePlannerAgent.class);

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private com.ruoyi.system.ai.tool.BehaviorTool behaviorTool;

    @Autowired
    private com.ruoyi.system.ai.tool.ResourceTool resourceTool;

    @Value("${edu.ai.resource-planner.llm-enabled:true}")
    private boolean llmPlannerEnabled;

    @Override public String agentName() { return "resourcePlanner"; }
    @Override public String displayName() { return "Resource Planner Agent"; }
    @Override public String agentRole() { return "Rank resources using profiles, review results, and behavior statistics, and explain what to study first"; }
    @Override public String[] capabilities() { return new String[]{"LLM resource ranking", "Recommendation explanation", "Learning package assembly", "Next-step suggestions"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "BehaviorTool", "ResourceTool", "EducationState"}; }

    public Map<String, Object> plan(EducationState state,
                                    List<Map<String, Object>> resources,
                                    List<Map<String, Object>> reviews,
                                    Map<String, Object> learningPath) {
        List<Map<String, Object>> ordered = new ArrayList<>();
        if (resources != null) {
            ordered.addAll(resources);
        }
        ordered.sort(Comparator
                .comparingInt((Map<String, Object> r) -> priority(state.profileJson(), stringValue(r.get("resourceType"))))
                .thenComparing((Map<String, Object> r) -> -numberValue(r.get("quality"), 0.0)));

        Map<String, Object> stats = behaviorTool.getRecentStats(state.userId(), 7);

        Map<String, Object> plan = null;
        if (llmPlannerEnabled) {
            try {
                plan = planByLlm(state, ordered, reviews, learningPath, stats);
            } catch (Exception e) {
                log.warn("ResourcePlannerAgent LLM resource planning failed; using rule-based fallback: {}", e.getMessage());
            }
        }
        if (plan == null) {
            plan = planByRules(state, ordered, reviews, learningPath, stats);
        }

        try {
            Long id = resourceTool.saveResource(
                    extractTopic(state) + " - Resource recommendation plan",
                    renderPlanContent(plan),
                    "article",
                    "Resource planning,resource_plan",
                    state.userId());
            plan.put("persistedId", "resource_plan:" + id);
        } catch (Exception e) {
            plan.put("persistedId", "");
            plan.put("persistError", AiFailureMessages.AI_UNAVAILABLE);
        }
        return plan;
    }

    private String renderPlanContent(Map<String, Object> plan) {
        StringBuilder content = new StringBuilder();
        appendField(content, "Topic", plan.get("topic"));
        appendField(content, "Recommendation strategy", plan.get("recommendStrategy"));

        Object packageValue = plan.get("packageSummary");
        if (packageValue instanceof Map<?, ?> packageSummary) {
            Object count = packageSummary.get("resourceCount");
            Object types = packageSummary.get("resourceTypes");
            if (count != null || types != null) {
                content.append("Resource package: ").append(count == null ? "" : count).append(" items");
                if (types != null) content.append(", including ").append(types);
                content.append('\n');
            }
        }

        Object orderedValue = plan.get("orderedResources");
        if (orderedValue instanceof List<?> ordered && !ordered.isEmpty()) {
            content.append("\nRecommended order: \n");
            int index = 1;
            for (Object value : ordered) {
                if (!(value instanceof Map<?, ?> item)) continue;
                Object name = item.get("displayName");
                if (name == null || String.valueOf(name).isBlank()) name = item.get("resourceType");
                Object rank = item.get("rank");
                content.append(rank == null ? index : rank).append(". ")
                        .append(name == null ? "learning resources" + index : name);
                Object reason = item.get("reason");
                if (reason != null && !String.valueOf(reason).isBlank()) content.append("：").append(reason);
                content.append('\n');
                Object useWhen = item.get("useWhen");
                if (useWhen != null && !String.valueOf(useWhen).isBlank()) {
                    content.append("When to use：").append(useWhen).append('\n');
                }
                index++;
            }
        }

        appendField(content, "Next step", plan.get("nextBestAction"));
        return content.toString().trim();
    }

    private void appendField(StringBuilder content, String label, Object value) {
        if (value != null && !String.valueOf(value).isBlank()) {
            content.append(label).append('：').append(value).append('\n');
        }
    }

    private Map<String, Object> planByLlm(EducationState state,
                                          List<Map<String, Object>> ordered,
                                          List<Map<String, Object>> reviews,
                                          Map<String, Object> learningPath,
                                          Map<String, Object> stats) {
        String output = chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(buildLlmSystemPrompt()),
                dev.langchain4j.data.message.UserMessage.from(buildLlmUserPrompt(state, ordered, reviews, learningPath, stats))
        )).aiMessage().text();
        com.alibaba.fastjson2.JSONObject json = AgentJsonSupport.parseFirstObject(output);
        List<Map<String, Object>> orderedResources = normalizeOrderedResources(json.get("orderedResources"), ordered, reviews, state);
        if (orderedResources.isEmpty() && !ordered.isEmpty()) {
            throw new IllegalArgumentException("LLM resource plan has no valid orderedResources");
        }

        Map<String, Object> plan = new LinkedHashMap<>();
        plan.put("agentName", agentName());
        plan.put("displayName", displayName());
        plan.put("topic", firstNonBlank(json.getString("topic"), extractTopic(state)));
        plan.put("recommendStrategy", firstNonBlank(json.getString("recommendStrategy"), strategy(state.profileJson(), stats)));
        plan.put("behaviorBasis", stats);
        plan.put("orderedResources", orderedResources);
        Object packageSummary = json.get("packageSummary");
        plan.put("packageSummary", packageSummary != null ? packageSummary : packageSummary(ordered, learningPath));
        plan.put("nextBestAction", firstNonBlank(json.getString("nextBestAction"), nextBestAction(ordered)));
        plan.put("planningMode", "llm");
        plan.put("riskControl", firstNonBlank(json.getString("riskControl"), ""));
        return plan;
    }

    private String buildLlmSystemPrompt() {
        return """
            You are ResourcePlannerAgent in an educational multi-agent system. Rank reviewed resources using the student profile, behavior data, and learning path.
            Write learner-facing prose in Simplified Chinese unless the user explicitly requests another language. Preserve the specified JSON keys and identifiers.
            Do not rank by fixed resource types. Explain why this student should use each resource at this time.

            Output only a JSON object, without Markdown. Use these fixed fields:
            {
              "topic": "Topic",
              "recommendStrategy": "Personalized recommendation strategy",
              "orderedResources": [{
                "rank": 1,
                "agentName": "...",
                "resourceType": "...",
                "displayName": "...",
                "persistedId": "...",
                "quality": 0.8,
                "reason": "Recommendation reason based on the profile, behavior, and review results",
                "useWhen": "When to use",
                "riskNote": "Risk warning for low-quality or pending resources"
              }],
              "packageSummary": {"resourceCount":0,"resourceTypes":[],"hasLearningPath":true,"packageName":"Personalized learning resource package"},
              "nextBestAction": "Most important next action",
              "riskControl": "How to mitigate low-quality, pending, or failed multimodal resources"
            }
            orderedResources may reference only persistedId values present in the input. Do not invent resources.
            """;
    }

    private String buildLlmUserPrompt(EducationState state,
                                      List<Map<String, Object>> ordered,
                                      List<Map<String, Object>> reviews,
                                      Map<String, Object> learningPath,
                                      Map<String, Object> stats) {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("userMessage", state.userMessage());
        input.put("entities", state.entitiesJson());
        input.put("profile", state.profileJson());
        input.put("behaviorStats", stats);
        input.put("resources", AgentJsonSupport.compactResources(ordered, 1200));
        input.put("reviews", reviews == null ? List.of() : reviews);
        input.put("learningPath", learningPath == null ? Map.of() : learningPath);
        return "Output resource-ranking recommendation JSON：\n" + com.alibaba.fastjson2.JSON.toJSONString(input);
    }

    private Map<String, Object> planByRules(EducationState state,
                                            List<Map<String, Object>> ordered,
                                            List<Map<String, Object>> reviews,
                                            Map<String, Object> learningPath,
                                            Map<String, Object> stats) {
        Map<String, Object> plan = new LinkedHashMap<>();
        plan.put("agentName", agentName());
        plan.put("displayName", displayName());
        plan.put("topic", extractTopic(state));
        plan.put("recommendStrategy", strategy(state.profileJson(), stats));
        plan.put("behaviorBasis", stats);
        plan.put("orderedResources", buildOrderedResources(state, ordered, reviews));
        plan.put("packageSummary", packageSummary(ordered, learningPath));
        plan.put("nextBestAction", nextBestAction(ordered));
        plan.put("planningMode", "rule_fallback");
        return plan;
    }

    private List<Map<String, Object>> normalizeOrderedResources(Object raw,
                                                                List<Map<String, Object>> ordered,
                                                                List<Map<String, Object>> reviews,
                                                                EducationState state) {
        List<Map<String, Object>> rawItems = AgentJsonSupport.mapList(raw);
        Map<String, Map<String, Object>> resourceById = new HashMap<>();
        for (Map<String, Object> resource : ordered) {
            String id = stringValue(resource.get("persistedId"));
            if (!id.isBlank()) {
                resourceById.put(id, resource);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 1;
        for (Map<String, Object> rawItem : rawItems) {
            String id = stringValue(rawItem.get("persistedId"));
            Map<String, Object> resource = resourceById.get(id);
            if (resource == null) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            String type = stringValue(resource.get("resourceType"));
            item.put("rank", numberAsInt(rawItem.get("rank"), rank++));
            item.put("agentName", resource.get("agentName"));
            item.put("resourceType", type);
            item.put("displayName", resource.get("displayName"));
            item.put("persistedId", resource.get("persistedId"));
            item.put("quality", resource.get("quality"));
            item.put("review", findReview(resource, reviews));
            item.put("reason", firstNonBlank(stringValue(rawItem.get("reason")), reason(state.profileJson(), type)));
            item.put("useWhen", firstNonBlank(stringValue(rawItem.get("useWhen")), useWhen(type)));
            item.put("riskNote", firstNonBlank(stringValue(rawItem.get("riskNote")), ""));
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> buildOrderedResources(EducationState state,
                                                            List<Map<String, Object>> ordered,
                                                            List<Map<String, Object>> reviews) {
        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 1;
        for (Map<String, Object> resource : ordered) {
            Map<String, Object> item = new LinkedHashMap<>();
            String type = stringValue(resource.get("resourceType"));
            item.put("rank", rank++);
            item.put("agentName", resource.get("agentName"));
            item.put("resourceType", type);
            item.put("displayName", resource.get("displayName"));
            item.put("persistedId", resource.get("persistedId"));
            item.put("quality", resource.get("quality"));
            item.put("review", findReview(resource, reviews));
            item.put("reason", reason(state.profileJson(), type));
            item.put("useWhen", useWhen(type));
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> packageSummary(List<Map<String, Object>> ordered,
                                               Map<String, Object> learningPath) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("resourceCount", ordered.size());
        summary.put("resourceTypes", ordered.stream()
                .map(r -> stringValue(r.get("resourceType")))
                .filter(s -> !s.isBlank())
                .distinct()
                .toList());
        summary.put("hasLearningPath", learningPath != null && !learningPath.isEmpty());
        summary.put("packageName", "Personalized learning resource package");
        return summary;
    }

    private String strategy(String profileJson, Map<String, Object> stats) {
        List<String> strategies = new ArrayList<>();
        if (profileJson != null && (profileJson.toLowerCase(java.util.Locale.ROOT).contains("visual") || profileJson.contains("\u89c6\u89c9"))) {
            strategies.add("Prioritize visual resources");
        }
        if (profileJson != null && profileJson.contains("weakPoints")) {
            strategies.add("Strengthen practice-based diagnosis");
        }
        Object totalActions = stats != null ? stats.get("totalActions") : null;
        if (numberValue(totalActions, 0.0) <= 2) {
            strategies.add("Use an accessible introductory sequence for new learners");
        }
        if (strategies.isEmpty()) {
            strategies.add("Understand concepts first, then practice and assess");
        }
        return String.join("；", strategies);
    }

    private String reason(String profileJson, String type) {
        if (("mindmap".equals(type) || "animation".equals(type) || "image".equals(type) || "video".equals(type))
                && profileJson != null && (profileJson.toLowerCase(java.util.Locale.ROOT).contains("visual") || profileJson.contains("\u89c6\u89c9"))) {
            return "The profile indicates a visual preference; use diagrams, illustrations, animations, or videos first to make abstract ideas concrete";
        }
        if ("quiz".equals(type) && profileJson != null && profileJson.contains("weakPoints")) {
            return "Weak points have been identified; use exercises for diagnosis and correction";
        }
        if ("document".equals(type)) return "First build a complete conceptual framework";
        if ("code".equals(type)) return "Apply concepts to executable tasks";
        if ("image".equals(type)) return "Turn abstract concepts into observable visual cues";
        if ("video".equals(type)) return "Show dynamic processes and classroom demonstrations";
        if ("reading".equals(type)) return "Deepen learning after class and verify authoritative sources";
        return "Supplement the current learning task";
    }

    private String useWhen(String type) {
        return switch (type) {
            case "document" -> "At the start of learning";
            case "mindmap" -> "When reviewing the structure after reading the document";
            case "image" -> "When first learning abstract concepts or needing a visual anchor";
            case "animation" -> "When concepts are abstract or processes are difficult to imagine";
            case "video" -> "When a dynamic demonstration or presentation is needed";
            case "code" -> "When hands-on verification and application are needed";
            case "quiz" -> "When checking mastery after an explanation";
            case "reading" -> "When extending knowledge or preparing a presentation";
            default -> "Use at the corresponding learning-path stage";
        };
    }

    private String nextBestAction(List<Map<String, Object>> ordered) {
        if (ordered.isEmpty()) return "Continue the conversation to clarify learning goals before generating resources";
        Map<String, Object> first = ordered.get(0);
        return "First study: " + stringValue(first.get("displayName")) + "; then proceed to the next stage";
    }

    private Map<String, Object> findReview(Map<String, Object> resource, List<Map<String, Object>> reviews) {
        if (reviews == null) return Map.of();
        String key = key(resource);
        for (Map<String, Object> review : reviews) {
            if (key.equals(key(review))) return review;
        }
        return Map.of();
    }

    private int priority(String profileJson, String type) {
        if (profileJson != null && (profileJson.toLowerCase(java.util.Locale.ROOT).contains("visual") || profileJson.contains("\u89c6\u89c9"))) {
            if ("mindmap".equals(type)) return 10;
            if ("image".equals(type)) return 15;
            if ("animation".equals(type)) return 20;
            if ("video".equals(type)) return 25;
        }
        return switch (type) {
            case "document" -> 10;
            case "mindmap" -> 20;
            case "image" -> 25;
            case "animation" -> 30;
            case "video" -> 35;
            case "code" -> 40;
            case "quiz" -> 50;
            case "reading" -> 60;
            default -> 90;
        };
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

    private double numberValue(Object value, double fallback) {
        if (value instanceof Number number) return number.doubleValue();
        try {
            return value == null ? fallback : Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return fallback;
        }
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
