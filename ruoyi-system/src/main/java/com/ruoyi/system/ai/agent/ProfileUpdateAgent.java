package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.tool.ProfileTool;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Profile update agent: six-dimensional learner profiles.
 *
 * Incrementally extract learning characteristics from conversation history:
 *   knowledgeLevel, cognitiveStyle, weakPoints, strengths, learningGoal, preferredResourceType
 *
 * Apply cooldown and intent filtering to avoid excessive LLM calls.
 *
 * @author edu-agent
 */
@Component
public class ProfileUpdateAgent implements EduAgent {

    private static final Logger log = LoggerFactory.getLogger(ProfileUpdateAgent.class);

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private ProfileTool profileTool;

    @Autowired
    private com.ruoyi.system.ai.service.ConversationService conversationService;

    @Override public String agentName() { return "profileUpdate"; }
    @Override public String displayName() { return "Profile Update Agent"; }
    @Override public String agentRole() { return "Incrementally extract six learning dimensions from conversations to build a dynamic learner profile"; }
    @Override public String[] capabilities() { return new String[]{"Feature extraction", "Profile construction"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "ProfileTool", "ConversationService"}; }

    /**
     * Update the profile with cooldown and intent filtering.
     */
    public String execute(EducationState state, String currentIntent) {
        Long uid = state.userId();

        // === Condition 1: casual conversation does not update the profile. ===
        if ("GENERAL_CHAT".equals(currentIntent)) {
            log.debug("ProfileUpdateAgent Skipping update: intent is GENERAL_CHAT");
            return profileTool.loadProfile(uid);
        }

        // === Condition 2: profile inquiries do not update the profile. ===
        if ("PROFILE_INQUIRY".equals(currentIntent)) {
            log.debug("ProfileUpdateAgent Skipping update: intent is PROFILE_INQUIRY");
            return profileTool.loadProfile(uid);
        }

        // === Condition 3: check the cooldown (default: 5 minutes). ===
        String existProfile = profileTool.loadProfile(uid);
        if (profileTool.isInCooldown(uid, 5)) {
            log.debug("ProfileUpdateAgent Skipping update: within the 5-minute cooldown");
            return existProfile;
        }

        log.info("ProfileUpdateAgent Starting profile update: userId={}, intent={}", uid, currentIntent);

        try {
            // 1. Load recent conversation history
            String recentContext = conversationService.getRecentContext(uid, 10);

            // 2. LLM Incrementally extract new characteristics
            String extractionPrompt = buildExtractionPrompt(existProfile, recentContext);
            String extractedFeatures = chatModel.chat(extractionPrompt);

            // 3. Only meaningful, schema-valid differences create a new profile version.
            ProfileTool.ProfileUpdateResult result = profileTool.applyProfileUpdate(
                    uid, extractedFeatures, state.sessionId(), state.userMessage());
            log.info("ProfileUpdateAgent Profile processing completed: userId={}, changed={}, reason={}",
                    uid, result.changed(), result.reason());
            return result.profileJson();

        } catch (Exception e) {
            log.error("ProfileUpdateAgent Profile update failed: userId={}, error={}", uid, e.getMessage(), e);
            return profileTool.loadProfile(uid);
        }
    }

    /**
     * Backward-compatible signature for calls without an intent parameter.
     */
    @Deprecated
    public String execute(EducationState state) {
        return execute(state, state.intent());
    }

    /**
     * Build the extraction prompt for the six-dimensional profile model.
     */
    private String buildExtractionPrompt(String existProfile, String recentContext) {
        return String.format("""
            You are an expert learning-profile analyst. Incrementally extract learner characteristics from the conversation.
            Write extracted descriptions and evidence explanations in Simplified Chinese unless the user explicitly requests another language. Preserve the specified JSON keys and enum values.

            ## Existing profile
            %s

            ## Recent conversation
            %s

            ## Extraction dimensions (6)
            - knowledgeLevel: Knowledge level (beginner/basic/intermediate/advanced/expert)
            - cognitiveStyle: Cognitive style (visual/auditory/hands-on/mixed)
            - weakPoints: Weak topics [{topic, errorCount}]
            - strengths: Strong topics [{topic, mastery, evidence}]
            - learningGoal: Learning objectives
            - preferredResourceType: Preferred resource types [{type, score:0-1}]

            ## Requirements
            - Extract only characteristics newly observed in this conversation
            - Provide evidence for every characteristic, quoting the conversation or explaining the inference
            - confidence must be between 0.0 and 1.0
            - Output {} when there are no new findings
            - Output plain JSON without a ```json wrapper
            {"dimensions":{"dimensionName":{"value":...,"confidence":0.8,"evidence":"..."}}}
            """, existProfile, recentContext);
    }
}
