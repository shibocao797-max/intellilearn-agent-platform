package com.ruoyi.system.ai.agent;

import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.tool.KnowledgeTool;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Further-reading agent: generates tiered reading materials, links, and reading order.
 *
 * @author edu-agent
 */
@Component
public class ReadingExpandAgent implements ResourceGenAgent {

    private static final Logger log = LoggerFactory.getLogger(ReadingExpandAgent.class);
    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+");

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private com.ruoyi.system.ai.tool.ResourceTool resourceTool;

    @Autowired
    private KnowledgeTool knowledgeTool;

    @Override public String agentName() { return "readingExpand"; }
    @Override public String resourceType() { return "reading"; }
    @Override public String displayName() { return "Further reading"; }
    @Override public String agentRole() { return "Recommend articles, papers, official documentation, and a reading order for the topic"; }
    @Override public String[] capabilities() { return new String[]{"Resource recommendations", "Reading path", "Difficulty levels", "Trusted source attribution"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "KnowledgeTool", "ResourceTool"}; }

    @Override
    public boolean shouldGenerate(EducationState state) {
        return !"GENERAL_CHAT".equals(state.intent());
    }

    @Override
    public String buildSystemPrompt(EducationState state) {
        String evidence = knowledgeTool.retrieveForPrompt(state.userMessage() + "\n" + state.entitiesJson(), 5);
        return String.format("""
            You are an expert curator of educational resources. Design a further-reading list for the topic based on the student profile.
            Write learner-facing prose in Simplified Chinese unless the user explicitly requests another language. Preserve exact source titles and URLs.

            ## Student profile
            %s

            ## Trusted evidence excerpts
            %s

            ## Output requirements
            Use Markdown and include the following sections:
            ### Reading objectives
            ### Reading order
            Use numbered items (1, 2, 3) to explain what to read first and why.
            ### Recommended materials
            Each entry must include a title, type (official documentation, textbook chapter, paper, blog, or practical guide), suitability, estimated time, and link.
            If the real link is uncertain, write Unverified. Do not invent a plausible-looking URL.
            ### Knowledge-base evidence
            List the knowledge-base excerpts supporting the reading order. If none match, state: No knowledge-base match; external links require human verification.
            ### Reading checkpoints
            ### Follow-up questions

            Cover introductory, advanced, and practical material, and explain the relevant profile dimension.
            """, state.profileJson(), evidence);
    }

    @Override
    public String buildUserPrompt(EducationState state) {
        return String.format("Generate further-reading material and a reading order for %s.", extractTopic(state));
    }

    @Override
    public String generate(EducationState state) {
        log.info("ReadingExpandAgent Starting further-reading generation...");
        return chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(buildSystemPrompt(state)),
                dev.langchain4j.data.message.UserMessage.from(buildUserPrompt(state))
        )).aiMessage().text();
    }

    @Override
    public String persist(EducationState state, String result) {
        Long resourceId = resourceTool.saveResource(
                extractTopic(state) + " - Further reading",
                result,
                "article",
                "Further reading,reading",
                state.userId());
        log.info("ReadingExpandAgent Persisted: id={}, userId={}", resourceId, state.userId());
        return "reading:" + resourceId;
    }

    @Override
    public double validate(String result) {
        if (result == null || result.isBlank()) return 0.0;
        String normalized = result.toLowerCase(Locale.ROOT);
        double score = 0.2;
        if (result.length() >= 500) score += 0.25;
        if (normalized.contains("reading order") || normalized.contains("\u9605\u8bfb\u987a\u5e8f")) score += 0.25;
        if (normalized.contains("suitability") || normalized.contains("\u9002\u5408\u7a0b\u5ea6")
                || normalized.contains("estimated time") || normalized.contains("\u9884\u8ba1\u65f6\u95f4")) score += 0.15;
        if (URL_PATTERN.matcher(result).find() || normalized.contains("unverified") || normalized.contains("\u5f85\u6838\u9a8c")) score += 0.15;
        return Math.min(1.0, score);
    }

    private String extractTopic(EducationState state) {
        try {
            String topic = com.alibaba.fastjson2.JSON.parseObject(state.entitiesJson()).getString("topic");
            if (topic != null && !topic.isBlank()) return topic;
        } catch (Exception ignored) {}
        return state.userMessage();
    }
}
