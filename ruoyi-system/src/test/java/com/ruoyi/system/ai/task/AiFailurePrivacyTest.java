package com.ruoyi.system.ai.task;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.system.ai.agent.LearningPathAgent;
import com.ruoyi.system.ai.agent.QualityReviewAgent;
import com.ruoyi.system.ai.agent.ResourceAgentRegistry;
import com.ruoyi.system.ai.agent.ResourceGenAgent;
import com.ruoyi.system.ai.agent.ResourcePlannerAgent;
import com.ruoyi.system.ai.graph.AgentProgressCallback;
import com.ruoyi.system.ai.graph.EducationGraphBuilder;
import com.ruoyi.system.ai.graph.EducationState;
import com.ruoyi.system.ai.task.EduAiTaskCancellationRegistry.CancellationToken;
import com.ruoyi.system.ai.tool.BehaviorTool;
import com.ruoyi.system.ai.tool.ResourceTool;
import com.ruoyi.system.domain.EduAiTask;
import com.ruoyi.system.domain.EduAiTaskEvent;
import com.ruoyi.system.domain.EduAiTaskStatus;
import com.ruoyi.system.mapper.EduAiTaskMapper;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskExecutor;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class AiFailurePrivacyTest
{
    private static final String SENTINEL = "SENTINEL_PRIVATE_PROVIDER_TOKEN_DATABASE_DETAIL";
    private static final String SAFE_MESSAGE =
        "AI service is temporarily unavailable. Please try again later";

    @Test
    void hidesFailuresFromSynchronousGraphResults() throws Exception
    {
        EducationGraphBuilder builder = builder();
        Object result = invoke(builder, "dispatchAgents", new Class<?>[]{EducationState.class}, state());
        assertSafe(result);
    }

    @Test
    void hidesFailuresFromProgressResultsAndDurableEvents() throws Exception
    {
        RecordingEvents events = new RecordingEvents();
        EduAiTaskProgressCallback callback = callback(events);
        Object result = invoke(builder(), "dispatchAgentsWithProgress",
            new Class<?>[]{EducationState.class, AgentProgressCallback.class}, state(), callback);
        assertSafe(((EducationState) result).data());
        assertFalse(events.payloads.isEmpty());
        assertSafe(events.payloads);
    }

    @Test
    void hidesRevisionFailuresFromCorrectionRecordsAndEvents() throws Exception
    {
        Map<String, Object> original = Map.of("agentName", "privateFailureGen",
            "resourceType", "article", "displayName", "Resource generator",
            "persistedId", "article:42", "success", true, "content", "A draft");
        Map<String, Object> review = Map.of("agentName", "privateFailureGen",
            "persistedId", "article:42", "decision", "REVISE", "passed", false);
        Map<String, Object> values = new LinkedHashMap<>(state().data());
        values.put(EducationState.GENERATED_RESOURCES, List.of(original));
        values.put(EducationState.REVIEW_RESULTS, List.of(review));
        RecordingEvents events = new RecordingEvents();
        Object result = invoke(builder(), "qualityCorrection",
            new Class<?>[]{EducationState.class, AgentProgressCallback.class},
            new EducationState(values), callback(events));
        assertSafe(result);
        assertSafe(events.payloads);
    }

    @Test
    @SuppressWarnings("unchecked")
    void hidesCompiledNodeFailureDetails() throws Exception
    {
        Function<EducationState, Map<String, Object>> failing = input -> {
            throw new IllegalStateException(SENTINEL);
        };
        Method method = EducationGraphBuilder.class.getDeclaredMethod("toAsync", Function.class);
        method.setAccessible(true);
        AsyncNodeAction<EducationState> action = (AsyncNodeAction<EducationState>) method.invoke(null, failing);
        assertSafe(action.apply(state()).join());
    }

    @Test
    void hidesPlanningPersistenceDetailsWithoutDiscardingThePlan() throws Exception
    {
        ResourceTool failingStorage = new ResourceTool() {
            @Override
            public Long saveResource(String title, String content, String type, String tags, Long userId)
            {
                throw new IllegalStateException(SENTINEL);
            }
        };
        LearningPathAgent learning = new LearningPathAgent();
        inject(learning, "resourceTool", failingStorage);
        Map<String, Object> path = learning.plan(state(), List.of(), List.of());
        assertSafe(path);
        assertTrue(path.containsKey("stages"));

        ResourcePlannerAgent planner = new ResourcePlannerAgent();
        inject(planner, "resourceTool", failingStorage);
        inject(planner, "behaviorTool", new BehaviorTool() {
            @Override public Map<String, Object> getRecentStats(Long userId, int days) { return Map.of(); }
        });
        assertSafe(planner.plan(state(), List.of(), List.of(), path));
    }

    @Test
    void neverPersistsRawTaskFailureDetails() throws Exception
    {
        TaskFixture fixture = new TaskFixture();
        fixture.lifecycle.fail("task-private", SENTINEL, fixture.callback);
        assertEquals(EduAiTaskStatus.FAILED, fixture.task.getStatus());
        assertEquals(SAFE_MESSAGE, fixture.task.getErrorMessage());
        assertSafe(fixture.events.payloads);
        assertEquals("task-private", fixture.events.lastTaskId);
    }

    @Test
    void keepsCancellationSeparateFromUnexpectedFailure() throws Exception
    {
        TaskFixture fixture = new TaskFixture();
        fixture.token.requestCancellation();
        fixture.lifecycle.fail("task-private", SENTINEL, fixture.callback);
        assertEquals(EduAiTaskStatus.CANCELLED, fixture.task.getStatus());
        assertNull(fixture.task.getErrorMessage());
        assertFalse(JSON.toJSONString(fixture.events.payloads).contains(SENTINEL));
    }

    @Test
    void protectsDirectFailureCallbacks()
    {
        RecordingEvents events = new RecordingEvents();
        callback(events).onError(SENTINEL);
        assertSafe(events.payloads);
    }

    @Test
    void protectsNestedTaskRunnerExceptions() throws Exception
    {
        TaskFixture fixture = new TaskFixture();
        EduAiTaskRunner runner = new EduAiTaskRunner();
        inject(runner, "taskMapper", fixture.mapper);
        inject(runner, "lifecycleService", fixture.lifecycle);
        inject(runner, "eventStore", fixture.events);
        inject(runner, "cancellationRegistry", new EduAiTaskCancellationRegistry());
        inject(runner, "taskExecutor", (TaskExecutor) Runnable::run);
        inject(runner, "graphBuilder", new EducationGraphBuilder() {
            @Override
            public EducationState executeWithProgress(Long userId, String message, String sessionId,
                                                       String context, AgentProgressCallback callback)
            {
                throw new IllegalStateException("Outer failure", new IllegalArgumentException(SENTINEL));
            }
        });
        runner.submit("task-private");
        assertEquals(SAFE_MESSAGE, fixture.task.getErrorMessage());
        assertSafe(fixture.events.payloads);
    }

    private static EducationGraphBuilder builder() throws Exception
    {
        EducationGraphBuilder builder = new EducationGraphBuilder();
        inject(builder, "agentRegistry", new ResourceAgentRegistry(List.of(new FailingAgent())));
        inject(builder, "asyncExecutor", (TaskExecutor) Runnable::run);
        inject(builder, "agentTimeoutSeconds", 5L);
        inject(builder, "resourceTool", new ResourceTool() {
            @Override public void markRejected(String id) {}
        });
        inject(builder, "qualityReviewAgent", new QualityReviewAgent() {
            @Override public List<Map<String, Object>> review(EducationState state, List<Map<String, Object>> data)
            {
                return List.of();
            }
            @Override public Map<String, Object> summary(List<Map<String, Object>> reviews)
            {
                return new LinkedHashMap<>();
            }
        });
        return builder;
    }

    private static EducationState state()
    {
        return new EducationState(Map.of(EducationState.USER_ID, 7L,
            EducationState.USER_MESSAGE, "Test a learning resource",
            EducationState.SESSION_ID, "session-private",
            EducationState.SELECTED_AGENTS, List.of("privateFailureGen")));
    }

    private static EduAiTaskProgressCallback callback(RecordingEvents events)
    {
        return new EduAiTaskProgressCallback("task-private", "session-private",
            EduAiTaskStatus.RUNNING, events, new CancellationToken());
    }

    private static void assertSafe(Object value)
    {
        String json = JSON.toJSONString(value);
        assertFalse(json.contains(SENTINEL), "Private exception details reached a public result");
        assertTrue(json.contains(SAFE_MESSAGE), "The existing failure contract needs a safe user message");
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) throws Exception
    {
        Method method = target.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    private static void inject(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class FailingAgent implements ResourceGenAgent
    {
        @Override public String agentName() { return "privateFailureGen"; }
        @Override public String resourceType() { return "article"; }
        @Override public String displayName() { return "Resource generator"; }
        @Override public String agentRole() { return "test"; }
        @Override public String[] capabilities() { return new String[0]; }
        @Override public String[] tools() { return new String[0]; }
        @Override public boolean shouldGenerate(EducationState state) { return true; }
        @Override public String buildSystemPrompt(EducationState state) { return ""; }
        @Override public String buildUserPrompt(EducationState state) { return ""; }
        @Override public String generate(EducationState state) { throw new IllegalStateException(SENTINEL); }
        @Override public String persist(EducationState state, String result)
        {
            throw new AssertionError("Failed resources must not be persisted");
        }
        @Override public String regenerate(EducationState state, String result, Map<String, Object> review)
        {
            throw new IllegalStateException(SENTINEL);
        }
    }

    private static final class RecordingEvents extends EduAiTaskEventStore
    {
        private final List<Object> payloads = new ArrayList<>();
        private String lastTaskId;

        @Override
        public EduAiTaskEvent append(String taskId, String sessionId, String eventType,
                                     String agentKey, String status, Object payload)
        {
            lastTaskId = taskId;
            payloads.add(payload);
            return new EduAiTaskEvent();
        }
    }

    private static final class TaskFixture
    {
        private final EduAiTask task = new EduAiTask();
        private final RecordingEvents events = new RecordingEvents();
        private final CancellationToken token = new CancellationToken();
        private final EduAiTaskProgressCallback callback = new EduAiTaskProgressCallback(
            "task-private", "session-private", EduAiTaskStatus.RUNNING, events, token);
        private final EduAiTaskLifecycleService lifecycle = new EduAiTaskLifecycleService();
        private final EduAiTaskMapper mapper;

        private TaskFixture() throws Exception
        {
            task.setTaskId("task-private");
            task.setSessionId("session-private");
            task.setUserId(7L);
            task.setMessage("A question");
            task.setStatus(EduAiTaskStatus.RUNNING);
            mapper = (EduAiTaskMapper) Proxy.newProxyInstance(EduAiTaskMapper.class.getClassLoader(),
                new Class<?>[]{EduAiTaskMapper.class}, (proxy, method, args) -> switch (method.getName())
                {
                    case "selectByTaskIdForUpdate", "selectByTaskId" -> task;
                    case "selectCancelRequested" -> false;
                    case "markRunning" -> 1;
                    case "markTerminal" -> {
                        task.setStatus((String) args[1]);
                        task.setErrorMessage((String) args[3]);
                        yield 1;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
            inject(lifecycle, "taskMapper", mapper);
        }
    }
}
