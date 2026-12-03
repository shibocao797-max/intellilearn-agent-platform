package com.ruoyi.system.ai.model;

import java.util.Collections;
import java.util.List;

/**
 * Dispatcher (IntentAnalysis) output model.
 *
 * Contains intent type, selected agents, and reasoning;
 * used by dispatchAgents for on-demand parallel execution.
 *
 * @author edu-agent
 */
public class DispatchResult {

    /** Intent type: RESOURCE_GEN/QUIZ_REQUEST/GENERAL_CHAT */
    private String intent;

    /** Agent names selected by the dispatcher, such as ["textReply","quizGen","mindmapGen"] */
    private List<String> selectedAgents;

    /** Extracted entities as JSON */
    private String entitiesJson;

    /** Recommendation reason */
    private String reason;

    /** Confidence */
    private double confidence;

    // === Static factories ===

    /** Safe fallback on JSON parsing failure: activate at least Text Reply Agent. */
    public static DispatchResult fallback() {
        DispatchResult r = new DispatchResult();
        r.intent = "GENERAL_CHAT";
        r.selectedAgents = List.of("textReply");
        r.entitiesJson = "{}";
        r.reason = "Dispatch analysis failed; activating the text reply agent by default";
        r.confidence = 0.0;
        return r;
    }

    /**
     * Parse LLM response JSON into DispatchResult.
     */
    public static DispatchResult fromJson(String jsonStr) {
        try {
            // Remove Markdown code fences.
            String cleaned = jsonStr.trim();
            if (cleaned.startsWith("```")) {
                int start = cleaned.indexOf("\n") + 1;
                int end = cleaned.lastIndexOf("```");
                if (start > 0 && end > start) {
                    cleaned = cleaned.substring(start, end).trim();
                }
            }

            var json = com.alibaba.fastjson2.JSON.parseObject(cleaned);
            DispatchResult r = new DispatchResult();
            r.intent = json.getString("intent");
            if (r.intent == null || r.intent.isBlank()) {
                r.intent = "GENERAL_CHAT";
            }

            // selectedAgents — Must be a List<String>
            var agentsArr = json.getJSONArray("selectedAgents");
            if (agentsArr != null && !agentsArr.isEmpty()) {
                r.selectedAgents = agentsArr.toJavaList(String.class);
            } else {
                // Fallback: activate at least textReply.
                r.selectedAgents = List.of("textReply");
            }

            // entities
            var entities = json.getJSONObject("entities");
            r.entitiesJson = entities != null ? entities.toJSONString() : "{}";

            r.reason = json.getString("reason");
            if (r.reason == null) r.reason = "";

            r.confidence = json.getDoubleValue("confidence");

            return r;
        } catch (Exception e) {
            return fallback();
        }
    }

    // === getters/setters ===

    public String getIntent() { return intent; }
    public void setIntent(String intent) { this.intent = intent; }

    public List<String> getSelectedAgents() { return selectedAgents; }
    public void setSelectedAgents(List<String> selectedAgents) { this.selectedAgents = selectedAgents; }

    public String getEntitiesJson() { return entitiesJson; }
    public void setEntitiesJson(String entitiesJson) { this.entitiesJson = entitiesJson; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
}
