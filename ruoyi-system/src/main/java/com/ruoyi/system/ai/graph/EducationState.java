package com.ruoyi.system.ai.graph;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shared education state extending LangGraph4j AgentState.
 *
 * All agents (nodes) share data through this state.
 * The profile (PROFILE_JSON) is continuously updated global context, not a prerequisite step.
 *
 * @author edu-agent
 */
public class EducationState extends AgentState {

    // ===== Input channels =====
    /** Current user message */
    public static final String USER_MESSAGE   = "user_message";
    /** User ID */
    public static final String USER_ID        = "user_id";
    /** Session ID (UUID) */
    public static final String SESSION_ID     = "session_id";
    /** Multi-agent collaboration trace ID for this turn */
    public static final String RUN_TRACE_ID   = "run_trace_id";
    /** Server-validated, untrusted attachment excerpts. Never contains storage URLs. */
    public static final String ATTACHMENT_CONTEXT = "attachment_context";

    // ===== Intent analysis =====
    /** Intent type: RESOURCE_GEN/QUIZ_REQUEST/GENERAL_CHAT */
    public static final String INTENT            = "intent";
    /** Extracted entities as JSON */
    public static final String ENTITIES          = "entities";
    /** Whether to recommend resources */
    public static final String SHOULD_RECOMMEND  = "should_recommend";
    /** Recommendation reason */
    public static final String RECOMMEND_REASON  = "recommend_reason";

    // ===== Profile (continuously updated and shared by all nodes) =====
    /** Complete learner profile JSON */
    public static final String PROFILE_JSON = "profile_json";

    // ===== Conversation messages (accumulated by Appender) =====
    /** Conversation message list */
    public static final String MESSAGES = "messages";

    // ===== Generated results (accumulated by Appender) =====
    /** Generated resource list */
    public static final String GENERATED_RESOURCES = "generated_resources";
    /** Active resources after review and correction; subsequent paths and recommendations use this list. */
    public static final String ACTIVE_RESOURCES = "active_resources";
    /** Generation status: IDLE/PENDING/RUNNING/DONE */
    public static final String GENERATION_STATUS   = "generation_status";

    // ===== Quality evaluation =====
    /** Quality scores by agent */
    public static final String QUALITY_SCORES = "quality_scores";
    /** Evaluation result JSON */
    public static final String EVAL_RESULT    = "eval_result";
    /** Per-resource review results from the review agent */
    public static final String REVIEW_RESULTS = "review_results";
    /** Correction records triggered by the review agent */
    public static final String QUALITY_CORRECTIONS = "quality_corrections";
    /** Personalized learning path produced by the path agent */
    public static final String LEARNING_PATH  = "learning_path";
    /** Recommended order and packaging strategy from the resource planner */
    public static final String RESOURCE_PLAN  = "resource_plan";
    /** Final learning recommendation for direct frontend/API display */
    public static final String FINAL_RECOMMENDATIONS = "final_recommendations";
    /** Explicit inter-agent message bus recording assignments, submissions, review returns, and correction responses */
    public static final String AGENT_MESSAGES = "agent_messages";
    /** Replayable multi-agent collaboration trace derived from agent_messages */
    public static final String COORDINATION_TRACE = "coordination_trace";
    /** Agent runtime state snapshot */
    public static final String AGENT_STATUSES = "agent_statuses";

    // ===== Control flow =====
    /** Next node name */
    public static final String NEXT_NODE   = "next_node";
    /** Error information */
    public static final String ERROR       = "error";
    /** Retry count */
    public static final String RETRY_COUNT = "retry_count";

    // ===== Dispatcher output (new) =====
    /** Agent names selected by the dispatcher, such as ["textReply","quizGen","mindmapGen"] */
    public static final String SELECTED_AGENTS = "selected_agents";
    /** Text reply content from TextReplyAgent */
    public static final String TEXT_REPLY = "text_reply";
    /** Progress events emitted when each agent completes */
    public static final String PROGRESS_EVENT = "progress_event";
    /** Current phase identifier for frontend display */
    public static final String CURRENT_PHASE = "current_phase";

    /**
     * Schema definition and merge strategy for each field
     * Channel.Default: New values replace old values
     * Channel.Appender: New values append to the list
     */
    @SuppressWarnings("unchecked")
    public static final Map<String, Channel<?>> SCHEMA;

    static {
        SCHEMA = Map.<String, Channel<?>>ofEntries(
            // === Default-value replacement channels ===
            Map.entry(USER_MESSAGE,        Channels.base(() -> "")),
            Map.entry(USER_ID,             Channels.base(() -> 0L)),
            Map.entry(SESSION_ID,          Channels.base(() -> "")),
            Map.entry(RUN_TRACE_ID,        Channels.base(() -> "")),
            Map.entry(ATTACHMENT_CONTEXT,  Channels.base(() -> "")),
            Map.entry(INTENT,              Channels.base(() -> "GENERAL_CHAT")),
            Map.entry(ENTITIES,            Channels.base(() -> "{}")),
            Map.entry(SHOULD_RECOMMEND,    Channels.base(() -> false)),
            Map.entry(RECOMMEND_REASON,    Channels.base(() -> "")),
            Map.entry(PROFILE_JSON,        Channels.base(() -> "{}")),
            Map.entry(ACTIVE_RESOURCES,    Channels.base(() -> List.of())),
            Map.entry(GENERATION_STATUS,   Channels.base(() -> "IDLE")),
            Map.entry(QUALITY_SCORES,      Channels.base(() -> Map.of())),
            Map.entry(EVAL_RESULT,         Channels.base(() -> "{}")),
            Map.entry(REVIEW_RESULTS,      Channels.base(() -> List.of())),
            Map.entry(QUALITY_CORRECTIONS, Channels.base(() -> List.of())),
            Map.entry(LEARNING_PATH,       Channels.base(() -> Map.of())),
            Map.entry(RESOURCE_PLAN,       Channels.base(() -> Map.of())),
            Map.entry(FINAL_RECOMMENDATIONS, Channels.base(() -> Map.of())),
            Map.entry(COORDINATION_TRACE,  Channels.base(() -> List.of())),
            Map.entry(AGENT_STATUSES,      Channels.base(() -> Map.of())),
            Map.entry(NEXT_NODE,           Channels.base(() -> "START")),
            Map.entry(ERROR,               Channels.base(() -> "")),
            Map.entry(RETRY_COUNT,         Channels.base(() -> 0)),
            // === New dispatcher fields ===
            Map.entry(SELECTED_AGENTS,    Channels.base(() -> List.of())),
            Map.entry(TEXT_REPLY,         Channels.base(() -> "")),
            Map.entry(PROGRESS_EVENT,     Channels.base(() -> Map.of())),
            Map.entry(CURRENT_PHASE,      Channels.base(() -> "START")),
            // === Appending accumulation channels ===
            Map.entry(MESSAGES,            Channels.appender(ArrayList::new)),
            Map.entry(GENERATED_RESOURCES, Channels.appender(ArrayList::new)),
            Map.entry(AGENT_MESSAGES,      Channels.appender(ArrayList::new))
        );
    }

    /**
     * Constructor
     */
    public EducationState(Map<String, Object> initData) {
        super(initData);
    }

    // ===== Type-safe accessors =====

    /** User message */
    public String userMessage() {
        return this.<String>value(USER_MESSAGE).orElse("");
    }

    /** User ID */
    public Long userId() {
        return this.<Long>value(USER_ID).orElse(0L);
    }

    /** Session ID */
    public String sessionId() {
        return this.<String>value(SESSION_ID).orElse("");
    }

    /** Multi-agent collaboration trace ID for this turn */
    public String runTraceId() {
        return this.<String>value(RUN_TRACE_ID).orElse("");
    }

    public String attachmentContext() {
        return this.<String>value(ATTACHMENT_CONTEXT).orElse("");
    }

    /** Intent type */
    public String intent() {
        return this.<String>value(INTENT).orElse("GENERAL_CHAT");
    }

    /** Entities JSON */
    public String entitiesJson() {
        return this.<String>value(ENTITIES).orElse("{}");
    }

    /** Recommendation reason */
    public String recommendReason() {
        return this.<String>value(RECOMMEND_REASON).orElse("");
    }

    /** Learner profile JSON */
    public String profileJson() {
        return this.<String>value(PROFILE_JSON).orElse("{}");
    }

    /** Agent list selected by the dispatcher */
    @SuppressWarnings("unchecked")
    public List<String> selectedAgents() {
        return this.<List<String>>value(SELECTED_AGENTS).orElse(List.of());
    }

    /** Text reply content */
    public String textReply() {
        return this.<String>value(TEXT_REPLY).orElse("");
    }

    /** Current phase identifier */
    public String currentPhase() {
        return this.<String>value(CURRENT_PHASE).orElse("START");
    }

    /** Review results */
    public List<Map<String, Object>> reviewResults() {
        return this.<List<Map<String, Object>>>value(REVIEW_RESULTS).orElse(List.of());
    }

    /** Active resources after review and correction */
    public List<Map<String, Object>> activeResources() {
        return this.<List<Map<String, Object>>>value(ACTIVE_RESOURCES).orElse(List.of());
    }

    /** Review correction records */
    public List<Map<String, Object>> qualityCorrections() {
        return this.<List<Map<String, Object>>>value(QUALITY_CORRECTIONS).orElse(List.of());
    }

    /** Learning path */
    public Map<String, Object> learningPath() {
        return this.<Map<String, Object>>value(LEARNING_PATH).orElse(Map.of());
    }

    /** Resource planning */
    public Map<String, Object> resourcePlan() {
        return this.<Map<String, Object>>value(RESOURCE_PLAN).orElse(Map.of());
    }

    /** Final learning recommendation */
    public Map<String, Object> finalRecommendations() {
        return this.<Map<String, Object>>value(FINAL_RECOMMENDATIONS).orElse(Map.of());
    }

    /** Explicit inter-agent messages */
    public List<Map<String, Object>> agentMessages() {
        return this.<List<Map<String, Object>>>value(AGENT_MESSAGES).orElse(List.of());
    }

    /** Multi-agent collaboration trace */
    public List<Map<String, Object>> coordinationTrace() {
        return this.<List<Map<String, Object>>>value(COORDINATION_TRACE).orElse(List.of());
    }

    /** Agent status */
    public Map<String, Object> agentStatuses() {
        return this.<Map<String, Object>>value(AGENT_STATUSES).orElse(Map.of());
    }
}
