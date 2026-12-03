package com.ruoyi.web.controller.system;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.system.domain.EduAiTask;
import com.ruoyi.system.domain.EduAiTaskEvent;
import com.ruoyi.system.domain.EduAiTaskStatus;
import com.ruoyi.system.service.IEduAiTaskService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AiResponsePrivacyTest
{
    private static final String SENTINEL = "SENTINEL_PRIVATE_STORED_FAILURE_DETAIL";
    private static final String SAFE_MESSAGE =
        "AI service is temporarily unavailable. Please try again later";

    @AfterEach
    void clearAuthentication()
    {
        SecurityContextHolder.clearContext();
    }

    @Test
    void protectsLegacyTaskErrorsWhileKeepingTheTaskReference() throws Exception
    {
        EduAiTask task = new EduAiTask();
        task.setTaskId("task-private");
        task.setSessionId("session-private");
        task.setStatus(EduAiTaskStatus.FAILED);
        task.setErrorMessage(SENTINEL);
        AjaxResult response = controller(task, List.of()).get("task-private");
        assertSafe(response);
        assertEquals("task-private", ((Map<?, ?>) response.get("data")).get("taskId"));
    }

    @Test
    void protectsLegacyTerminalErrorEventsWithoutHidingOtherEvents() throws Exception
    {
        EduAiTaskEvent error = new EduAiTaskEvent();
        error.setTaskId("task-private");
        error.setEventType("error");
        error.setPayloadJson(JSON.toJSONString(Map.of("message", SENTINEL)));
        EduAiTaskEvent token = new EduAiTaskEvent();
        token.setTaskId("task-private");
        token.setEventType("token");
        token.setPayloadJson(JSON.toJSONString(Map.of("token", "A useful explanation")));
        AjaxResult response = controller(new EduAiTask(), List.of(error, token))
            .events("task-private", 0L);
        assertSafe(response);
        assertTrue(JSON.toJSONString(response).contains("A useful explanation"));
    }

    @Test
    void protectsLiveSseErrorPayloads()
    {
        RecordingEmitter transport = new RecordingEmitter();
        new ProgressEventEmitter(transport).onError(SENTINEL);
        assertSafe(transport.data);
    }

    @Test
    void protectsTransportCompletionErrors()
    {
        RecordingEmitter transport = new RecordingEmitter();
        new ProgressEventEmitter(transport).completeWithError(new IllegalStateException(SENTINEL));
        assertNotNull(transport.failure);
        assertEquals(SAFE_MESSAGE, transport.failure.getMessage());
        assertNull(transport.failure.getCause());
    }

    private static void assertSafe(Object value)
    {
        String json = JSON.toJSONString(value);
        assertFalse(json.contains(SENTINEL));
        assertTrue(json.contains(SAFE_MESSAGE));
    }

    private static EduAiTaskController controller(EduAiTask task, List<EduAiTaskEvent> events) throws Exception
    {
        SysUser user = new SysUser();
        user.setUserId(7L);
        LoginUser principal = new LoginUser(user, Set.of());
        principal.setUserId(7L);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(principal, null));
        IEduAiTaskService service = (IEduAiTaskService) Proxy.newProxyInstance(
            IEduAiTaskService.class.getClassLoader(), new Class<?>[]{IEduAiTaskService.class},
            (proxy, method, args) -> switch (method.getName())
            {
                case "getTask" -> task;
                case "getEvents" -> events;
                default -> throw new UnsupportedOperationException(method.getName());
            });
        EduAiTaskController controller = new EduAiTaskController();
        Field field = EduAiTaskController.class.getDeclaredField("taskService");
        field.setAccessible(true);
        field.set(controller, service);
        return controller;
    }

    private static final class RecordingEmitter extends SseEmitter
    {
        private final List<Object> data = new ArrayList<>();
        private Throwable failure;

        @Override
        public void send(SseEventBuilder builder)
        {
            builder.build().forEach(item -> data.add(item.getData()));
        }

        @Override
        public void completeWithError(Throwable error)
        {
            failure = error;
        }
    }
}
