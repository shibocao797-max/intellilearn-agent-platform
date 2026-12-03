package com.ruoyi.web.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.ai.support.AiFailureMessages;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class MimoAsrService {

    private static final Logger log = LoggerFactory.getLogger(MimoAsrService.class);
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final int MAX_AUDIO_BYTES = 10 * 1024 * 1024;
    private static final long MAX_AUDIO_BASE64_LENGTH = ((MAX_AUDIO_BYTES + 2L) / 3L) * 4L;

    private final OkHttpClient okHttpClient = new OkHttpClient.Builder().build();

    @Value("${MIMO_ASR_ENABLED:true}")
    private boolean enabled;

    @Value("${MIMO_ASR_BASE_URL:https://token-plan-cn.xiaomimimo.com/v1}")
    private String baseUrl;

    @Value("${MIMO_ASR_API_KEY:}")
    private String apiKey;

    @Value("${MIMO_ASR_MODEL:mimo-v2.5-asr}")
    private String model;

    public String transcribe(String audioBase64, String mimeType) {
        if (!enabled) {
            throw new ServiceException(AiFailureMessages.SPEECH_UNAVAILABLE);
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new ServiceException(AiFailureMessages.SPEECH_UNAVAILABLE);
        }
        if (audioBase64 == null || audioBase64.isBlank()) {
            throw new ServiceException("Audio payload is empty");
        }
        if (!isSupportedMimeType(mimeType)) {
            throw new ServiceException("Unsupported audio mime type");
        }

        if (audioBase64.length() > MAX_AUDIO_BASE64_LENGTH
                || !audioBase64.matches("^[A-Za-z0-9+/]*={0,2}$")) {
            throw new ServiceException("Audio payload is invalid or exceeds MiMo 10MB limit");
        }
        long approxBytes = (audioBase64.length() * 3L) / 4L;
        if (approxBytes > MAX_AUDIO_BYTES) {
            throw new ServiceException("Audio file exceeds MiMo 10MB limit");
        }

        JSONObject root = new JSONObject();
        root.put("model", model);
        root.put("messages", new JSONArray());
        JSONObject message = new JSONObject();
        message.put("role", "user");
        JSONArray content = new JSONArray();
        JSONObject inputAudio = new JSONObject();
        inputAudio.put("type", "input_audio");
        inputAudio.put("input_audio", Map.of("data", "data:" + mimeType + ";base64," + audioBase64));
        content.add(inputAudio);
        message.put("content", content);
        root.getJSONArray("messages").add(message);
        root.put("asr_options", Map.of("language", "zh"));

        try {
            Request request = new Request.Builder()
                    .url(normalizeBaseUrl(baseUrl) + "/chat/completions")
                    .header("api-key", apiKey)
                    .post(RequestBody.create(root.toJSONString().getBytes(StandardCharsets.UTF_8), JSON_MEDIA_TYPE))
                    .build();
            try (Response response = okHttpClient.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    log.warn("Speech transcription provider returned HTTP {}", response.code());
                    throw new ServiceException(AiFailureMessages.SPEECH_UNAVAILABLE);
                }

                JSONObject payload = JSON.parseObject(responseBody);
                JSONArray choices = payload.getJSONArray("choices");
                if (choices == null || choices.isEmpty()) {
                    throw new ServiceException(AiFailureMessages.SPEECH_UNAVAILABLE);
                }

                JSONObject firstChoice = choices.getJSONObject(0);
                JSONObject messagePayload = firstChoice != null ? firstChoice.getJSONObject("message") : null;
                String text = messagePayload != null ? messagePayload.getString("content") : null;
                if (text == null) {
                    throw new ServiceException(AiFailureMessages.SPEECH_UNAVAILABLE);
                }
                return text.trim();
            }
        } catch (IOException | RuntimeException e) {
            // Provider bodies and exception messages may contain private upstream diagnostics.
            log.warn("Speech transcription request failed: {}", e.getClass().getSimpleName());
            throw new ServiceException(AiFailureMessages.SPEECH_UNAVAILABLE);
        }
    }

    private boolean isSupportedMimeType(String mimeType) {
        return "audio/wav".equalsIgnoreCase(mimeType) || "audio/mpeg".equalsIgnoreCase(mimeType) || "audio/mp3".equalsIgnoreCase(mimeType);
    }

    private String normalizeBaseUrl(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

}
