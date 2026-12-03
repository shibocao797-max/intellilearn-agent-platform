package com.ruoyi.system.ai.support;

import java.util.LinkedHashMap;
import java.util.Map;

/** Executable contract test for keeping media URLs intact during redaction. */
public final class UserFacingTextSanitizerContractTest
{
    public static void main(String[] args)
    {
        String imageUrl = "https://platform-outputs.agnes-ai.space/images/t2i/demo.png";
        String videoUrl = "https://platform-outputs.agnes-ai.space/videos/agnes-video-v2.0/demo.mp4";
        String corruptedVideoUrl = "https://platform-outputs.AI \u52a9\u624b-ai.space/videos/\u5a92\u4f53\u670d\u52a1-v2.0/demo.mp4";

        require(imageUrl.equals(UserFacingTextSanitizer.sanitize(imageUrl)),
            "plain media URL was changed by sanitizer");
        require(videoUrl.equals(UserFacingTextSanitizer.sanitize(corruptedVideoUrl)),
            "legacy corrupted media URL was not repaired");
        require(UserFacingTextSanitizer.sanitize("\u7531 Agnes \u751f\u6210\u7684\u914d\u56fe").contains("AI assistant"),
            "provider name in learner-facing copy was not redacted");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("provider", "agnes");
        payload.put("url", imageUrl);
        payload.put("video_url", videoUrl);
        payload.put("preview_url", corruptedVideoUrl);
        payload.put("message", "Agnes image is ready");

        @SuppressWarnings("unchecked")
        Map<String, Object> sanitized = (Map<String, Object>) UserFacingTextSanitizer.sanitizeValue(payload);
        require(imageUrl.equals(sanitized.get("url")), "url field was changed");
        require(videoUrl.equals(sanitized.get("video_url")), "snake_case video_url field was changed");
        require(videoUrl.equals(sanitized.get("preview_url")), "legacy corrupted URL field was not repaired");
        require("AI assistant".equals(sanitized.get("provider")), "provider field was not redacted");
        require(String.valueOf(sanitized.get("message")).contains("Media service"),
            "nested learner-facing message was not redacted");
    }

    private static void require(boolean condition, String message)
    {
        if (!condition)
        {
            throw new AssertionError(message);
        }
    }
}
