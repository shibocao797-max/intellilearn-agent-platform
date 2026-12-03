package com.ruoyi.web.controller.system;

import com.ruoyi.system.ai.graph.AgentProgressCallback;
import com.ruoyi.system.ai.support.AiFailureMessages;
import com.ruoyi.system.ai.support.UserFacingTextSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thread-safe SSE event emitter - encapsulates SseEmitter for use by multiple Agent concurrent push events
 *
 * Implement the AgentProgressCallback interface, and all on* methods ensure thread safety through synchronized(sendLock).
 * After capturing IOException, the clientDisconnected flag is set so that the caller can terminate early.
 *
 * @author edu-agent
 */
public class ProgressEventEmitter implements AgentProgressCallback {

    private static final Logger log = LoggerFactory.getLogger(ProgressEventEmitter.class);

    private final SseEmitter emitter;
    private final Object sendLock = new Object();
    /** Whether the client is disconnected - set by each send* method after capturing IOException */
    private volatile boolean clientDisconnected = false;

    /**
     * Constructor - timeout/error callback that copies the original SseEmitter
     */
    public ProgressEventEmitter(SseEmitter emitter) {
        this.emitter = emitter;
        // Redirect the callback of the original emitter to the disconnection detection of this wrapper
        emitter.onTimeout(() -> {
            this.clientDisconnected = true;
            log.debug("SSE timeout, clientDisconnected=true");
        });
        emitter.onError(ex -> {
            this.clientDisconnected = true;
            log.debug("SSE error, clientDisconnected=true: {}", ex.getMessage());
        });
    }

    // ===== AgentProgressCallback interface implementation (all thread-safe) =====

    @Override
    public void onPhase(String phase) {
        sendEvent("phase", phase);
    }

    @Override
    public void onIntent(String intent, String reason) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("intent", intent);
        data.put("recommendReason", reason);
        sendEvent("intent", data);
    }

    @Override
    public void onSelectedAgents(List<String> agentNames) {
        sendEvent("selectedAgents", agentNames);
    }

    @Override
    public void onAgentProgress(String agentName, String displayName, String status, Long durationMs) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("agentName", agentName);
        data.put("displayName", displayName);
        data.put("status", status);
        if (durationMs != null) {
            data.put("durationMs", durationMs);
        }
        sendEvent("agentProgress", data);
    }

    @Override
    public void onResource(Map<String, Object> resourceData) {
        sendEvent("resource", resourceData);
    }

    @Override
    public void onAgentMessage(Map<String, Object> messageData) {
        sendEvent("agentMessage", messageData);
    }

    @Override
    public void onReview(Map<String, Object> reviewData) {
        sendEvent("review", reviewData);
    }

    @Override
    public void onRevisionStart(Map<String, Object> revisionData) {
        sendEvent("revisionStart", revisionData);
    }

    @Override
    public void onRevisionResource(Map<String, Object> resourceData) {
        sendEvent("revisionResource", resourceData);
    }

    @Override
    public void onRevisionDone(Map<String, Object> revisionSummary) {
        sendEvent("revisionDone", revisionSummary);
    }

    @Override
    public void onLearningPath(Map<String, Object> pathData) {
        sendEvent("learningPath", pathData);
    }

    @Override
    public void onResourcePlan(Map<String, Object> planData) {
        sendEvent("resourcePlan", planData);
    }

    @Override
    public void onFinalRecommendations(Map<String, Object> recommendationData) {
        sendEvent("finalRecommendations", recommendationData);
    }

    @Override
    public void onToken(String token) {
        sendEvent("token", UserFacingTextSanitizer.sanitize(token));
    }

    @Override
    public void onTokenDone() {
        sendEvent("tokenDone", "");
    }

    @Override
    public void onDone() {
        sendEvent("done", "complete");
    }

    @Override
    public void onError(String msg) {
        sendEvent("error", AiFailureMessages.AI_UNAVAILABLE);
    }

    @Override
    public boolean isDisconnected() {
        // Transport loss only stops writes to this emitter. It must not cancel AI execution.
        return false;
    }

    // ===== Convenient method =====

    /** Complete SSE flow */
    public void complete() {
        emitter.complete();
    }

    /** SSE stream ended with error */
    public void completeWithError(Throwable error) {
        emitter.completeWithError(new IllegalStateException(AiFailureMessages.AI_UNAVAILABLE));
    }

    // ===== internal implementation =====

    /**
     * The bottom sending entry for all events, synchronized ensures thread safety
     */
    private void sendEvent(String eventName, Object data) {
        if (clientDisconnected) {
            // The client has been disconnected and will no longer try to send to avoid duplication IOException
            return;
        }
        synchronized (sendLock) {
            if (clientDisconnected) {
                return;
            }
            try {
                emitter.send(SseEmitter.event().name(eventName)
                        .data(UserFacingTextSanitizer.sanitizeValue(data)));
            } catch (IOException e) {
                // It is normal for the client to disconnect (such as closing the page midway), and record debug level logs
                clientDisconnected = true;
                log.debug("Failed to send SSE event [{}]; client disconnected: {}", eventName, e.getMessage());
            }
        }
    }
}
