package com.ruoyi.web.service;

import com.ruoyi.common.exception.ServiceException;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

class MimoAsrServicePrivacyTest
{
    private static final String SENTINEL = "SENTINEL_PRIVATE_ASR_PROVIDER_DETAIL";
    private static final String SAFE_MESSAGE =
        "Speech transcription is temporarily unavailable. Please try again later";

    @Test
    void hidesProviderHttpErrorBodies() throws Exception
    {
        MimoAsrService service = service(chain -> response(chain, 502,
            "{\"error\":{\"message\":\"" + SENTINEL + "\"}}"));
        assertEquals(SAFE_MESSAGE, assertThrows(ServiceException.class,
            () -> service.transcribe("YQ==", "audio/wav")).getMessage());
    }

    @Test
    void hidesTransportExceptionDetails() throws Exception
    {
        MimoAsrService service = service(chain -> { throw new IOException(SENTINEL); });
        assertEquals(SAFE_MESSAGE, assertThrows(ServiceException.class,
            () -> service.transcribe("YQ==", "audio/wav")).getMessage());
    }

    @Test
    void hidesMalformedProviderResponseDetails() throws Exception
    {
        MimoAsrService service = service(chain -> response(chain, 200, SENTINEL));
        assertEquals(SAFE_MESSAGE, assertThrows(ServiceException.class,
            () -> service.transcribe("YQ==", "audio/wav")).getMessage());
    }

    @Test
    void preservesSuccessfulTranscriptsAndUserValidation() throws Exception
    {
        MimoAsrService service = service(chain -> response(chain, 200,
            "{\"choices\":[{\"message\":{\"content\":\"A short answer.\"}}]}"));
        assertEquals("A short answer.", service.transcribe("YQ==", "audio/wav"));
        assertEquals("Audio payload is empty", assertThrows(ServiceException.class,
            () -> service.transcribe("", "audio/wav")).getMessage());
        assertEquals("Unsupported audio mime type", assertThrows(ServiceException.class,
            () -> service.transcribe("YQ==", "text/plain")).getMessage());
    }

    private static MimoAsrService service(Interceptor interceptor) throws Exception
    {
        MimoAsrService service = new MimoAsrService();
        inject(service, "enabled", true);
        inject(service, "apiKey", "synthetic-test-key");
        inject(service, "model", "test-asr");
        inject(service, "baseUrl", "https://asr.example.test/v1");
        inject(service, "okHttpClient", new OkHttpClient.Builder().addInterceptor(interceptor).build());
        return service;
    }

    private static Response response(Interceptor.Chain chain, int status, String body)
    {
        return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
            .code(status).message("Synthetic response")
            .body(ResponseBody.create(body, MediaType.get("application/json"))).build();
    }

    private static void inject(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
