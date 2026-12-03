package com.ruoyi.system.ai.graph;

import java.util.List;
import java.util.Map;

/**
 * Agent Execution progress callback defined in ruoyi-system to avoid a dependency on Spring MVC (SseEmitter).
 *
 * Implemented by ruoyi-admin's ProgressEventEmitter to push events through SseEmitter.
 * The graph layer depends only on this interface, not SSE transport details.
 *
 * @author edu-agent
 */
public interface AgentProgressCallback {

    /** Phase progress */
    void onPhase(String phase);

    /** Intent recognition result */
    void onIntent(String intent, String reason);

    /** Agent list selected by the dispatcher */
    void onSelectedAgents(List<String> agentNames);

    /** Per-agent progress update (started/completed/failed) */
    void onAgentProgress(String agentName, String displayName, String status, Long durationMs);

    /** A generated resource card */
    void onResource(Map<String, Object> resourceData);

    /** Explicit inter-agent messages(assignments, review requests, correction responses, and planning handoffs) */
    default void onAgentMessage(Map<String, Object> messageData) {}

    /** Review results */
    default void onReview(Map<String, Object> reviewData) {}

    /** Start of review-triggered resource correction */
    default void onRevisionStart(Map<String, Object> revisionData) {}

    /** New resource generated after correction */
    default void onRevisionResource(Map<String, Object> resourceData) {}

    /** Resource correction completed */
    default void onRevisionDone(Map<String, Object> revisionSummary) {}

    /** Personalized learning path */
    default void onLearningPath(Map<String, Object> pathData) {}

    /** Resource recommendation plan */
    default void onResourcePlan(Map<String, Object> planData) {}

    /** Final recommendation result */
    default void onFinalRecommendations(Map<String, Object> recommendationData) {}

    /** Streaming text token */
    void onToken(String token);

    /** Text stream ended */
    void onTokenDone();

    /** Stream ended */
    void onDone();

    /** Error information */
    void onError(String msg);

    /** Whether disconnected (client disconnect or timeout) */
    boolean isDisconnected();
}
