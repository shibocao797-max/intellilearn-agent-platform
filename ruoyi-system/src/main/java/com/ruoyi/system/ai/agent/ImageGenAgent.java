package com.ruoyi.system.ai.agent;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.media.AgnesMediaClient;
import com.ruoyi.system.ai.tool.ResourceTool;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Image generation Agent backed by Agnes Image API.
 */
@Component
public class ImageGenAgent implements ResourceGenAgent {

    private static final Logger log = LoggerFactory.getLogger(ImageGenAgent.class);

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private AgnesMediaClient agnesMediaClient;

    @Autowired
    private ResourceTool resourceTool;

    @Override public String agentName() { return "imageGen"; }
    @Override public String resourceType() { return "image"; }
    @Override public String displayName() { return "Educational illustration"; }
    @Override public String agentRole() { return "Generate educational illustrations, concept diagrams, cover images, and video keyframes"; }
    @Override public String[] capabilities() { return new String[]{"Text-to-image", "Educational illustration", "Keyframe", "Visual resources"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "AgnesImageAPI", "ResourceTool"}; }

    @Override
    public boolean shouldGenerate(EducationState state) {
        String message = state.userMessage();
        String profile = state.profileJson();
        return containsAny(message, "\u56fe\u7247", "image", "\u63d2\u56fe", "illustration", "\u56fe\u89e3", "diagram", "\u793a\u610f\u56fe", "schematic", "\u914d\u56fe", "illustration", "\u5c01\u9762", "cover", "\u5173\u952e\u5e27", "Keyframe", "\u53ef\u89c6\u5316", "visualization")
                || containsAny(profile, "\u89c6\u89c9", "visual");
    }

    @Override
    public String buildSystemPrompt(EducationState state) {
        return String.format("""
            You are an educational visual designer. Turn the learning topic into an English prompt for an AI text-to-image model.

            Student profile:
            %s

            Requirements:
            - The image must support understanding; omit unrelated decoration.
            - Suitable for classroom projection and resource cards.
            - Include subjects, relationships, composition, style, text constraints, and exclusions.
            - Do not request large amounts of small text in the image.

            Output only the final image prompt as one paragraph, without Markdown.
            """, state.profileJson());
    }

    @Override
    public String buildUserPrompt(EducationState state) {
        return String.format("Topic: %s\nUser question: %s", extractTopic(state), state.userMessage());
    }

    @Override
    public String generate(EducationState state) {
        log.info("ImageGenAgent starts image generation.");
        String imagePrompt = chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(buildSystemPrompt(state)),
                dev.langchain4j.data.message.UserMessage.from(buildUserPrompt(state))
        )).aiMessage().text();
        Map<String, Object> media = agnesMediaClient.generateImage(imagePrompt, "1024x768");
        media.put("topic", extractTopic(state));
        media.put("prompt", imagePrompt);
        media.put("usage", "Educational illustration/concept diagram/video keyframe");
        return JSON.toJSONString(media, JSONWriter.Feature.PrettyFormat);
    }

    @Override
    public String persist(EducationState state, String result) {
        String imageUrl = extractJsonText(result, "url");
        Long resourceId = resourceTool.saveMediaResource(
                extractTopic(state) + " - Educational illustration",
                result,
                "image",
                "Educational illustration,image,agnes,keyframe,visual",
                state.userId(),
                imageUrl,
                imageUrl,
                null);
        log.info("ImageGenAgent persisted resource: id={}, userId={}", resourceId, state.userId());
        return "image:" + resourceId;
    }

    @Override
    public double validate(String result) {
        if (result == null || result.isBlank()) return 0.0;
        double score = 0.3;
        if (result.contains("\"provider\":\"agnes\"") || result.contains("\"provider\": \"agnes\"")) score += 0.15;
        if (result.contains("\"prompt\"")) score += 0.2;
        if (result.contains("\"url\"") || result.contains("\"b64_json\"")) score += 0.25;
        if (result.contains("\"completed\"")) score += 0.1;
        if (result.contains("config_missing")) score = 0.45;
        return Math.min(1.0, score);
    }

    @Override
    public String regenerate(EducationState state, String previousResult, Map<String, Object> review) {
        if (previousResult != null && previousResult.contains("config_missing")) {
            return previousResult;
        }
        return ResourceGenAgent.super.regenerate(state, previousResult, review);
    }

    private String extractTopic(EducationState state) {
        try {
            String topic = JSON.parseObject(state.entitiesJson()).getString("topic");
            if (topic != null && !topic.isBlank()) return topic;
        } catch (Exception ignored) {}
        return state.userMessage();
    }

    private String extractJsonText(String json, String key) {
        try {
            String value = JSON.parseObject(json).getString(key);
            return value == null || value.isBlank() ? null : value;
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean containsAny(String text, String... keywords) {
        if (text == null) return false;
        String normalized = text.toLowerCase(Locale.ROOT);
        for (String keyword : keywords) {
            if (keyword != null && !keyword.isBlank() && normalized.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
