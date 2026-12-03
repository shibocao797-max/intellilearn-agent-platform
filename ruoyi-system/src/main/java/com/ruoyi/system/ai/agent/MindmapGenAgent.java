package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Mind-map generation agent: generates hierarchical knowledge structures in Markmap format.
 *
 * @author edu-agent
 */
@Component
public class MindmapGenAgent implements ResourceGenAgent {

    private static final Logger log = LoggerFactory.getLogger(MindmapGenAgent.class);

    @Autowired
    private ChatModel chatModel;  // DeepSeek-V4

    @Autowired
    private com.ruoyi.system.ai.tool.MindmapTool mindmapTool;

    @Override public String agentName() { return "mindmapGen"; }
    @Override public String resourceType() { return "mindmap"; }
    @Override public String displayName() { return "mind map"; }
    @Override public String agentRole() { return "Generate Markmap knowledge maps for visual learners"; }
    @Override public String[] capabilities() { return new String[]{"Knowledge structuring", "Concept relationships", "Hierarchical breakdown", "Visual presentation"}; }
    @Override public String[] tools() { return new String[]{"ChatModel"}; }

    @Override
    public boolean shouldGenerate(EducationState state) {
        // Generate mind maps for a visual cognitive style.
        String profile = state.profileJson();
        return profile != null && profile.contains("\"visual\"");
    }

    @Override
    public String buildSystemPrompt(EducationState state) {
        return """
            You are an expert at structuring knowledge. Organize concepts as a PlantUML mind map.
            Write node labels in Simplified Chinese unless the user explicitly requests another language. Preserve PlantUML syntax.

            **Follow this exact format without additional explanatory text:**
            @startmindmap
            * Central topic
            ** First-level branch (core concept 1)
            *** Second-level branch (subconcept)
            **** Third-level detail (specific concept)
            *** Second-level branch (subconcept 2)
            ** First-level branch (core concept 2)
            @endmindmap

            Rules:
            - Start with @startmindmap and end with @endmindmap; between them use only nodes starting with *
            - Represent levels using asterisks: * = root, ** = first level, *** = second level, **** = third level (at most 4 levels)
            - Keep each node label within 15 characters
            - Use clear logical relationships: parent nodes summarize their children
            - Cover all core concepts in the topic
            """;
    }

    @Override
    public String buildUserPrompt(EducationState state) {
        String topic = extractTopic(state);
        return String.format("Generate a knowledge-structure mind map for %s.", topic);
    }

    @Override
    public String generate(EducationState state) {
        log.info("MindmapGenAgent Starting mind-map generation...");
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
        // Read userId from state so generated mind maps belong to the current user.
        Long resourceId = mindmapTool.renderAndSave(topic, result, state.userId());
        log.info("MindmapGenAgent mind mapPersisted: id={}, topic={}, userId={}",
                resourceId, topic, state.userId());
        return "mindmap:" + resourceId;
    }

    private String extractTopic(EducationState state) {
        try {
            String entities = state.entitiesJson();
            return com.alibaba.fastjson2.JSON.parseObject(entities).getString("topic");
        } catch (Exception e) { return state.userMessage(); }
    }
}
