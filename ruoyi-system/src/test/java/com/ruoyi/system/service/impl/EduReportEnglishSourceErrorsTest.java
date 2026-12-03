package com.ruoyi.system.service.impl;

import com.ruoyi.system.ai.tool.BehaviorTool;
import com.ruoyi.system.ai.tool.ProfileTool;
import com.ruoyi.system.mapper.QuizRecordMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class EduReportEnglishSourceErrorsTest {
    @Test
    void repeatedQuizFailuresProduceOneConsistentEnglishSourceLabel() throws Exception {
        EduReportServiceImpl service = new EduReportServiceImpl();
        inject(service, "behaviorTool", new BehaviorTool() {
            @Override
            public Map<String, Object> getRecentStats(Long userId, int days) {
                return Map.of("available", true);
            }
        });
        inject(service, "profileTool", new ProfileTool() {
            @Override
            public String loadProfile(Long userId) {
                return "{}";
            }
        });
        inject(service, "quizRecordMapper", Proxy.newProxyInstance(QuizRecordMapper.class.getClassLoader(),
                new Class<?>[]{QuizRecordMapper.class}, (proxy, method, args) -> {
                    throw new IllegalStateException("Data source unavailable");
                }));

        Map<String, Object> summary = service.getSummary(1L, 7);
        assertEquals(List.of("quiz"), summary.get("sourceErrors"));
        assertFalse((Boolean) summary.get("quizAvailable"));
    }

    private static void inject(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
