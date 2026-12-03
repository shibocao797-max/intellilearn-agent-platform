package com.ruoyi.framework.config;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.system.ai.service.ConversationService;
import com.ruoyi.system.domain.ConversationHistory;
import com.ruoyi.system.mapper.ConversationHistoryMapper;
import com.ruoyi.system.mapper.ConversationSessionMapper;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;

import static org.junit.jupiter.api.Assertions.*;

/** Uses only an explicitly opted-in, disposable localhost Redis instance and random test keys. */
@EnabledIfEnvironmentVariable(named = "CONVERSATION_TEST_REDIS_PORT", matches = "[0-9]+")
class ConversationServiceRedisIntegrationTest
{
    @Test
    void productionLuaAndSerializerKeepBoundedHistoryAndLargeIds() throws Exception
    {
        try (Fixture fixture = new Fixture())
        {
            for (int i = 0; i < 25; i++) fixture.add("message-" + i);
            fixture.template.opsForValue().set(fixture.legacyKey(), "legacy-string-data");
            fixture.service.saveMessage(7L, fixture.session, "user", "message-25", null);
            StringBuilder expected = new StringBuilder();
            for (int i = 6; i <= 25; i++) expected.append("user: message-").append(i).append('\n');
            assertEquals(expected.toString(), fixture.service.getRecentMessages(7L, fixture.session, 999));
            List<Object> messages = fixture.template.opsForList().range(fixture.key(), 0, -1);
            assertEquals(20, messages.size());
            assertEquals("9007199254741016", ((Map<?, ?>) messages.get(19)).get("id"));
            assertTrue(fixture.template.getExpire(fixture.key(), TimeUnit.SECONDS) > 86300);

            fixture.add("missed-during-outage");
            fixture.service.saveMessage(7L, fixture.session, "user", "after-outage", null);
            String context = fixture.service.getRecentMessages(7L, fixture.session, 20);
            assertTrue(context.endsWith("user: missed-during-outage\nuser: after-outage\n"));
            assertEquals(20, fixture.template.opsForList().size(fixture.key()));
            assertEquals("legacy-string-data", fixture.template.opsForValue().get(fixture.legacyKey()));
        }
    }

    @Test
    void failedWriteDoesNotReuseStaleRealRedisListAfterRecovery() throws Exception
    {
        try (Fixture fixture = new Fixture())
        {
            fixture.service.saveMessage(7L, fixture.session, "user", "before-outage", null);
            fixture.cache.redisTemplate = new RedisTemplate<Object, Object>() {
                @Override
                public <T> T execute(RedisScript<T> script, RedisSerializer<?> argsSerializer,
                    RedisSerializer<T> resultSerializer, List<Object> keys, Object... args)
                {
                    throw new IllegalStateException("Simulated Redis outage");
                }
                @Override public Boolean delete(Object key) { throw new IllegalStateException("Simulated Redis outage"); }
            };
            fixture.service.saveMessage(7L, fixture.session, "user", "during-outage", null);
            fixture.cache.redisTemplate = fixture.template;
            assertEquals("user: before-outage\nuser: during-outage\n",
                fixture.service.getRecentMessages(7L, fixture.session, 20));
            assertEquals(1L, fixture.template.opsForList().size(fixture.key()), "Fixture must preserve a stale real list");
        }
    }

    @Test
    void concurrentLuaAppendsKeepBothMessages() throws Exception
    {
        try (Fixture fixture = new Fixture())
        {
            var executor = Executors.newFixedThreadPool(2);
            try
            {
                var first = executor.submit(() -> fixture.service.saveMessage(7L, fixture.session, "user", "first", null));
                var second = executor.submit(() -> fixture.service.saveMessage(7L, fixture.session, "assistant", "second", null));
                first.get(10, TimeUnit.SECONDS);
                second.get(10, TimeUnit.SECONDS);
                String context = fixture.service.getRecentMessages(7L, fixture.session, 20);
                assertTrue(context.contains("user: first\n"));
                assertTrue(context.contains("assistant: second\n"));
                assertEquals(2L, fixture.template.opsForList().size(fixture.key()));
            }
            finally
            {
                executor.shutdownNow();
                assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
            }
        }
    }

    private static final class Fixture implements AutoCloseable
    {
        final String session = "redis-test-" + UUID.randomUUID();
        final AtomicLong ids = new AtomicLong(9007199254740990L);
        final List<ConversationHistory> rows = new ArrayList<>();
        final LettuceConnectionFactory factory;
        final RedisTemplate<Object, Object> template;
        final RedisCache cache = new RedisCache();
        final ConversationService service = new ConversationService();

        Fixture() throws Exception
        {
            int port = Integer.parseInt(System.getenv("CONVERSATION_TEST_REDIS_PORT"));
            assertTrue(port >= 1024 && port <= 65535, "Use an explicit unprivileged disposable Redis port");
            factory = new LettuceConnectionFactory("127.0.0.1", port);
            factory.afterPropertiesSet();
            factory.start();
            template = new RedisConfig().redisTemplate(factory);
            cache.redisTemplate = template;
            inject("redisCache", cache);
            inject("historyMapper", Proxy.newProxyInstance(ConversationHistoryMapper.class.getClassLoader(),
                new Class<?>[] {ConversationHistoryMapper.class}, (proxy, method, args) -> {
                    synchronized (this)
                    {
                        if ("insertHistory".equals(method.getName())) { insert((ConversationHistory) args[0]); return 1; }
                        if ("selectRecentBySession".equals(method.getName()))
                            return rows.stream().filter(row -> args[0].equals(row.getUserId()) && args[1].equals(row.getSessionId()))
                                .sorted(Comparator.comparing(ConversationHistory::getCreateTime)
                                    .thenComparing(ConversationHistory::getId).reversed())
                                .limit((int) args[2]).toList();
                        return method.getReturnType() == int.class ? 1 : List.of();
                    }
                }));
            inject("sessionMapper", Proxy.newProxyInstance(ConversationSessionMapper.class.getClassLoader(),
                new Class<?>[] {ConversationSessionMapper.class}, (proxy, method, args) ->
                    method.getReturnType() == int.class ? 1 : List.of()));
        }

        void add(String content)
        {
            ConversationHistory row = new ConversationHistory();
            row.setUserId(7L);
            row.setSessionId(session);
            row.setRole("user");
            row.setContent(content);
            insert(row);
        }

        synchronized void insert(ConversationHistory row)
        {
            row.setId(ids.incrementAndGet());
            row.setCreateTime(new Date(1700000000000L));
            rows.add(row);
        }

        void inject(String name, Object value) throws Exception
        {
            Field field = ConversationService.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(service, value);
        }

        String key() { return "chat:v2:7:" + session; }
        String legacyKey() { return "chat:7:" + session; }

        @Override public void close()
        {
            try { template.delete(List.of(key(), legacyKey())); }
            finally { factory.destroy(); }
        }
    }
}
