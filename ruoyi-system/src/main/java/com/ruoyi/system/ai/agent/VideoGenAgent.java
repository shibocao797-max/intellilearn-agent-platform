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
 * Real video generation Agent backed by Agnes Video async API.
 */
@Component
public class VideoGenAgent implements ResourceGenAgent {

    private static final Logger log = LoggerFactory.getLogger(VideoGenAgent.class);

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private AgnesMediaClient agnesMediaClient;

    @Autowired
    private ResourceTool resourceTool;

    @Override public String agentName() { return "videoGen"; }
    @Override public String resourceType() { return "video"; }
    @Override public String displayName() { return "Educational video"; }
    @Override public String agentRole() { return "Submit educational video generation tasks and save the video_id, status, and video URL"; }
    @Override public String[] capabilities() { return new String[]{"Text-to-video", "Image-to-video", "Video task polling", "Multimodal learning resources"}; }
    @Override public String[] tools() { return new String[]{"ChatModel", "AgnesVideoAPI", "ResourceTool"}; }

    @Override
    public boolean shouldGenerate(EducationState state) {
        return containsAny(state.userMessage(), "real video", "educational video", "short video", "video file",
                "mp4", "text-to-video", "image-to-video", "\u771f\u5b9e\u89c6\u9891", "\u6559\u5b66\u89c6\u9891",
                "\u77ed\u89c6\u9891", "\u89c6\u9891\u6587\u4ef6", "\u6587\u751f\u89c6\u9891", "\u56fe\u751f\u89c6\u9891");
    }

    @Override
    public String buildSystemPrompt(EducationState state) {
        return String.format("""
            You are an educational short-video director. Turn the learning topic into an English prompt for a text-to-video model.

            Student profile:
            %s

            Requirements:
            - Describe an approximately five-second classroom teaching video.
            - Include subjects, camera movements, dynamic processes, visual style, and exclusions.
            - The visuals must explain a concept, not resemble an advertisement or purely atmospheric footage.
            - Do not request large amounts of small text in the video.

            Output only the final video prompt as one paragraph, without Markdown.
            """, state.profileJson());
    }

    @Override
    public String buildUserPrompt(EducationState state) {
        return String.format("Topic: %s\nUser question: %s", extractTopic(state), state.userMessage());
    }

    @Override
    public String generate(EducationState state) {
        log.info("VideoGenAgent starts video task.");
        String videoPrompt = chatModel.chat(List.of(
                dev.langchain4j.data.message.SystemMessage.from(buildSystemPrompt(state)),
                dev.langchain4j.data.message.UserMessage.from(buildUserPrompt(state))
        )).aiMessage().text();
        Map<String, Object> media = agnesMediaClient.createVideo(videoPrompt, null);
        media.put("topic", extractTopic(state));
        media.put("prompt", videoPrompt);
        media.put("workflow", "async_video_task");
        media.put("async", true);
        media.put("userMessage", "The video generation task has been created. Query its status using videoId.");
        return JSON.toJSONString(media, JSONWriter.Feature.PrettyFormat);
    }

    @Override
    public String persist(EducationState state, String result) {
        String videoUrl = extractJsonText(result, "videoUrl");
        Long resourceId = resourceTool.saveMediaResource(
                extractTopic(state) + " - Educational video",
                result,
                "video",
                "Educational video,video,agnes,multimodal,async",
                state.userId(),
                videoUrl,
                null,
                "About 5 seconds");
        log.info("VideoGenAgent persisted resource: id={}, userId={}", resourceId, state.userId());
        return "video:" + resourceId;
    }

    @Override
    public double validate(String result) {
        if (result == null || result.isBlank()) return 0.0;
        double score = 0.35;
        if (result.contains("\"provider\":\"agnes\"") || result.contains("\"provider\": \"agnes\"")) score += 0.15;
        if (result.contains("\"prompt\"")) score += 0.15;
        if (result.contains("\"videoId\"")) score += 0.2;
        if (result.contains("\"videoUrl\"")) score += 0.15;
        if (result.contains("config_missing")) score = 0.45;
        if (result.contains("\"fallback\"")) score = 0.45;
        if (result.contains("\"pending\"") || result.contains("\"submitted\"")) score = Math.max(score, 0.72);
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
