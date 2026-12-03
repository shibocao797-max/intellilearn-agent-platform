package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.tool.KnowledgeTool;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Document generation agent: generates structured Markdown learning documents.
 *
 * @author edu-agent
 */
@Component
public class DocGenAgent implements ResourceGenAgent {

    private static final Logger log = LoggerFactory.getLogger(DocGenAgent.class);

    @Autowired
    private ChatModel chatModel;  // DeepSeek-V4

    @Autowired
    private com.ruoyi.system.ai.tool.ResourceTool resourceTool;

    @Autowired
    private KnowledgeTool knowledgeTool;

    @Override public String agentName() { return "docGen"; }
    @Override public String resourceType() { return "document"; }
    @Override public String displayName() { return "Learning document"; }
    @Override public String agentRole() { return "Generate personalized Markdown learning documents adapted to the learner's level and cognitive style"; }
    @Override public String[] capabilities() { return new String[]{"Document generation", "Concept explanations", "Worked examples", "Chapter structure"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "KnowledgeTool", "ResourceTool"}; }

    @Override
    public boolean shouldGenerate(EducationState state) {
        // Documents suit most learning scenarios and are almost always generated.
        return true;
    }

    @Override
    public String buildSystemPrompt(EducationState state) {
        String subject = extractSubject(state);
        String cogStyle = extractCognitiveStyle(state);
        String weakPoints = extractWeakPoints(state);
        String evidence = knowledgeTool.retrieveForPrompt(state.userMessage() + "\n" + state.entitiesJson(), 5);
        return String.format("""
            You are an expert educational document author in %s.
            Write a personalized educational document based on the learner profile: knowledge level, cognitive style, and weak points.

            ## Trusted evidence excerpts
            %s

            Document structure:
            # Title
            ## Learning objectives
            - Objective 1
            - Objective 2
            ## Core concepts
            ### Concept 1
            Explanation + example
            ### Concept 2
            Explanation + example
            ## Practical applications
            ## Common misconceptions
            ## Chapter summary
            ## Reflection questions
            ## Evidence sources
            List the titles and sources of the knowledge-base excerpts used. If none match, state: No knowledge-base match; key facts require human verification.

            Style: adapt to the %s cognitive style and focus on weak topics such as %s.
            Write the title, headings, and body in Simplified Chinese unless the user explicitly requests another language.
            Illustrate each concept with concrete examples; preserve code, identifiers, and exact evidence references.
            Accuracy: prioritize the trusted evidence excerpts. Do not invent textbooks, papers, links, or facts.
            """, subject, evidence, cogStyle, weakPoints);
    }

    @Override
    public String buildUserPrompt(EducationState state) {
        String topic = extractTopic(state);
        String level = extractKnowledgeLevel(state);
        return String.format("Write an educational document about %s, with difficulty appropriate for a learner at the %s level.", topic, level);
    }

    @Override
    public String generate(EducationState state) {
        log.info("DocGenAgent Starting document generation...");
        String systemPrompt = buildSystemPrompt(state);
        String userPrompt = buildUserPrompt(state);

        return chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(systemPrompt),
                dev.langchain4j.data.message.UserMessage.from(userPrompt)
        )).aiMessage().text();
    }

    @Override
    public String persist(EducationState state, String result) {
        String topic = extractTopic(state);
        // Read userId from state so generated resources belong to the current user.
        Long resourceId = resourceTool.saveDocument(topic, result, "Educational document", state.userId());
        log.info("DocGenAgent documentPersisted: id={}, topic={}, userId={}, length={}",
                resourceId, topic, state.userId(), result.length());
        return "doc:" + resourceId;
    }

    // === Helper methods ===

    private String extractSubject(EducationState state) {
        String entities = state.entitiesJson();
        if (entities.contains("subject")) {
            try {
                return com.alibaba.fastjson2.JSON.parseObject(entities).getString("subject");
            } catch (Exception ignored) {}
        }
        return "Computer science";
    }

    private String extractTopic(EducationState state) {
        String entities = state.entitiesJson();
        if (entities.contains("topic")) {
            try {
                return com.alibaba.fastjson2.JSON.parseObject(entities).getString("topic");
            } catch (Exception ignored) {}
        }
        return state.userMessage();
    }

    private String extractKnowledgeLevel(EducationState state) {
        String profile = state.profileJson();
        if (profile != null && profile.contains("beginner")) return "Beginner";
        if (profile != null && profile.contains("advanced")) return "Advanced";
        return "Intermediate";
    }

    private String extractCognitiveStyle(EducationState state) {
        String profile = state.profileJson();
        if (profile != null && profile.contains("visual")) return "Visual";
        if (profile != null && profile.contains("verbal")) return "Verbal";
        return "Mixed";
    }

    private String extractWeakPoints(EducationState state) {
        String profile = state.profileJson();
        if (profile != null && profile.contains("weakPoints")) {
            try {
                var json = com.alibaba.fastjson2.JSON.parseObject(profile);
                var dims = json.getJSONObject("dimensions");
                if (dims != null) {
                    var wp = dims.getJSONObject("weakPoints");
                    if (wp != null) return wp.getJSONArray("value").toString();
                }
            } catch (Exception ignored) {}
        }
        return "To be identified";
    }
}
