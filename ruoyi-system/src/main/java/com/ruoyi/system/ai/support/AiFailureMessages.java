package com.ruoyi.system.ai.support;

/** Fixed public messages for unexpected AI failures; diagnostics belong in server logs. */
public final class AiFailureMessages
{
    public static final String AI_UNAVAILABLE =
        "AI service is temporarily unavailable. Please try again later";
    public static final String SPEECH_UNAVAILABLE =
        "Speech transcription is temporarily unavailable. Please try again later";

    private AiFailureMessages()
    {
    }
}
