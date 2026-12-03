package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;

/**
 * Common interface for resource generation agents.
 *
 * Extends EduAgent with resource generation methods.
 * All resource generation agents implement this interface.
 * To add an agent, implement this interface and annotate with @Component for automatic registration.
 * No changes to existing code are required.
 *
 * @author edu-agent
 */
public interface ResourceGenAgent extends EduAgent {

    /** Unique agent identifier, such as "docGen"、"quizGen" */
    String agentName();

    /** Generated resource type, matching edu_resource.type, such as "document"、"quiz"、"mindmap"、"code" */
    String resourceType();

    /** English resource type display name, such as "Learning document" or "Exercises". */
    String displayName();

    /**
     * Determine whether this agent should participate in generation.
     * @param state Current education state, including profile, intent, and recommended types.
     */
    boolean shouldGenerate(EducationState state);

    /** Build the system prompt. */
    String buildSystemPrompt(EducationState state);

    /** Build the user prompt. */
    String buildUserPrompt(EducationState state);

    /**
     * Generate content through the LLM.
     * @param state Current education state
     * @return Generated result text
     */
    String generate(EducationState state);

    /**
     * Regenerate based on quality-review feedback.
     *
     * The default regenerates once; agents requiring stronger collaboration may override this method
     * to explicitly include review issues and suggestions in the revision prompt.
     *
     * @param state Current education state
     * @param previousResult First-generation result
     * @param review Review agent feedback on the first result
     * @return Revised resource content
     */
    @SuppressWarnings("unchecked")
    default String regenerate(EducationState state, String previousResult, java.util.Map<String, Object> review) {
        java.util.Map<String, Object> merged = new java.util.HashMap<>(state.data());
        String feedback = buildRevisionPrompt(state, previousResult, review);
        merged.put(EducationState.USER_MESSAGE, feedback);
        return generate(new EducationState(merged));
    }

    /**
     * Build the revision prompt after a resource is returned by review.
     *
     * Prefer revisionPrompt from QualityReviewAgent; when absent,
     * build fallback revision instructions from issues/suggestions/resourceRef.
     */
    @SuppressWarnings("unchecked")
    default String buildRevisionPrompt(EducationState state, String previousResult, java.util.Map<String, Object> review) {
        java.util.Map<String, Object> request = latestRevisionRequest(state, review);
        java.util.Map<String, Object> requestPayload = java.util.Map.of();
        if (request != null && request.get("payload") instanceof java.util.Map<?, ?> payload) {
            requestPayload = new java.util.LinkedHashMap<>((java.util.Map<String, Object>) payload);
        }
        Object explicitPrompt = requestPayload.getOrDefault("revisionPrompt",
                review != null ? review.get("revisionPrompt") : "");
        String revisionPrompt = explicitPrompt == null ? "" : String.valueOf(explicitPrompt);
        String feedback = String.format("""
            %s

            You have received a REVISION_REQUEST from the quality-review agent. Rewrite this resource based on that message.
            Message ID: %s
            Request ID: %s
            Review rewriting instructions: %s
            Review issues: %s
            Revision suggestions: %s
            Resource reference: %s

            Previous resource:
            %s
            """,
                state.userMessage(),
                request != null ? request.get("messageId") : "direct-call",
                requestPayload.getOrDefault("revisionRequestId", ""),
                !revisionPrompt.isBlank() ? revisionPrompt : "Address the review issues and improve the resource quality.",
                requestPayload.getOrDefault("issues", review != null ? review.get("issues") : "None"),
                requestPayload.getOrDefault("suggestions", review != null ? review.get("suggestions") : "None"),
                requestPayload.getOrDefault("resourceRef", java.util.Map.of()),
                previousResult != null && previousResult.length() > 3000
                        ? previousResult.substring(0, 3000) : previousResult);
        return feedback;
    }

    @SuppressWarnings("unchecked")
    private java.util.Map<String, Object> latestRevisionRequest(EducationState state,
                                                                java.util.Map<String, Object> review) {
        String requestId = revisionRequestId(review);
        java.util.List<java.util.Map<String, Object>> messages = state.agentMessages();
        for (int i = messages.size() - 1; i >= 0; i--) {
            java.util.Map<String, Object> message = messages.get(i);
            if (!"REVISION_REQUEST".equals(String.valueOf(message.get("type")))) continue;
            if (!agentName().equals(String.valueOf(message.get("toAgent")))) continue;
            Object payloadObj = message.get("payload");
            if (payloadObj instanceof java.util.Map<?, ?> payload) {
                Object id = ((java.util.Map<String, Object>) payload).get("revisionRequestId");
                if (!requestId.equals(String.valueOf(id))) continue;
            }
            return message;
        }
        return null;
    }

    private String revisionRequestId(java.util.Map<String, Object> review) {
        if (review == null) return "rev-" + agentName();
        String key = String.valueOf(review.get("agentName")) + "|" + String.valueOf(review.get("persistedId"));
        return "rev-" + key.replaceAll("[^a-zA-Z0-9_-]", "-");
    }

    /**
     * Persist generated results.
     * @param state  Current education state
     * @param result Generated result text
     * @return Persisted resource ID or URL
     */
    String persist(EducationState state, String result);

    /**
     * Validate generated result quality.
     * @param result Generated result text
     * @return Quality score from 0.0 to 1.0; nonempty results pass by default.
     */
    default double validate(String result) {
        return (result != null && !result.isBlank()) ? 1.0 : 0.0;
    }
}
