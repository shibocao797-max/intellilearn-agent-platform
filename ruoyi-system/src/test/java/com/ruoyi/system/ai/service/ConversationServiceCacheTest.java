package com.ruoyi.system.ai.service;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ConversationHistory;
import com.ruoyi.system.mapper.ConversationHistoryMapper;
import com.ruoyi.system.mapper.ConversationSessionMapper;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;

import static org.junit.jupiter.api.Assertions.*;

class ConversationServiceCacheTest
{
    @Test
    void cacheMissRecoversOnlyTheLatestOwnedSessionMessages() throws Exception
    {
        Fixture fixture = new Fixture();
        for (int i = 0; i < 30; i++) fixture.history.add(7L, "session-1", "user", "message-" + i);
        fixture.history.add(8L, "session-1", "user", "other-user");
        fixture.history.add(7L, "session-2", "user", "other-session");

        String context = fixture.service.getRecentMessages(7L, " session-1 ", Integer.MAX_VALUE);

        assertEquals(expectedRange(10, 30), context);
        assertEquals(20, fixture.history.lastLimit);
        assertEquals(7L, fixture.history.lastUser);
        assertEquals("session-1", fixture.history.lastSession);
        assertEquals(0, fixture.history.unboundedQueries);
    }

    @Test
    void redisFailureDoesNotLosePersistedContext() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.redis.unavailable = true;
        assertDoesNotThrow(() -> fixture.service.saveMessage(7L, "session-1", "user", "saved", null));
        assertEquals("user: saved\n", fixture.service.getRecentMessages(7L, "session-1", 2));
        assertEquals(1, fixture.history.rows.size());
    }

    @Test
    void legacyStringCacheCannotOverrideDurableHistory() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.history.add(7L, "session-1", "user", "durable");
        fixture.redis.strings.put("chat:7:session-1", "[{\"role\":\"user\",\"content\":\"legacy\"}]");
        assertEquals("user: durable\n", fixture.service.getRecentMessages(7L, "session-1", 20));
    }

    @Test
    void concurrentSavesDoNotOverwriteEachOther() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.redis.legacyReadBarrier = new CountDownLatch(2);
        var executor = Executors.newFixedThreadPool(2);
        try
        {
            var first = executor.submit(() -> fixture.service.saveMessage(7L, "session-1", "user", "first", null));
            var second = executor.submit(() -> fixture.service.saveMessage(7L, "session-1", "assistant", "second", null));
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
            String context = fixture.service.getRecentMessages(7L, "session-1", 20);
            assertTrue(context.contains("user: first\n"));
            assertTrue(context.contains("assistant: second\n"));
            assertEquals(2, fixture.redis.atomicWrites);
            assertEquals(2, fixture.redis.lists.get("chat:v2:7:session-1").size());
        }
        finally
        {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void listCacheIsBoundedAndDoesNotDuplicateColdStartSnapshot() throws Exception
    {
        Fixture fixture = new Fixture();
        for (int i = 0; i < 30; i++)
            fixture.service.saveMessage(7L, "session-1", "user", "message-" + i, null);
        int queriesBeforeRead = fixture.history.boundedQueries;
        assertEquals(expectedRange(10, 30), fixture.service.getRecentMessages(7L, "session-1", 1000));
        assertNotNull(fixture.redis.lists.get("chat:v2:7:session-1"), "Versioned list cache was not written");
        assertEquals(20, fixture.redis.lists.get("chat:v2:7:session-1").size());
        assertEquals(86400, fixture.redis.ttlSeconds);
        assertEquals(queriesBeforeRead, fixture.history.boundedQueries, "Warm cache should avoid a database read");
    }

    @Test
    void firstAppendAfterExpiryRestoresExistingDurableHistory() throws Exception
    {
        Fixture fixture = new Fixture();
        for (int i = 0; i < 20; i++) fixture.history.add(7L, "session-1", "user", "message-" + i);
        fixture.service.saveMessage(7L, "session-1", "user", "message-20", null);
        assertEquals(expectedRange(1, 21), fixture.service.getRecentMessages(7L, "session-1", 20));
    }

    @Test
    void successfulAppendRepairsMessagesMissedDuringRedisOutage() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.service.saveMessage(7L, "session-1", "user", "before-outage", null);
        fixture.redis.unavailable = true;
        fixture.service.saveMessage(7L, "session-1", "user", "during-outage", null);
        fixture.redis.unavailable = false;
        fixture.service.saveMessage(7L, "session-1", "assistant", "after-outage", null);
        assertEquals("user: before-outage\nuser: during-outage\nassistant: after-outage\n",
            fixture.service.getRecentMessages(7L, "session-1", 20));
    }

    @Test
    void failedAppendCannotExposeStaleWarmCacheAfterRedisRecovers() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.service.saveMessage(7L, "session-1", "user", "before-outage", null);
        fixture.redis.unavailable = true;
        fixture.service.saveMessage(7L, "session-1", "assistant", "during-outage", null);
        fixture.redis.unavailable = false;
        assertEquals("user: before-outage\nassistant: during-outage\n",
            fixture.service.getRecentMessages(7L, "session-1", 20));
    }

    @Test
    void failedDeleteEvictionCannotExposeDeletedHistoryAfterRedisRecovers() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.service.saveMessage(7L, "session-1", "user", "deleted-message", null);
        fixture.redis.unavailable = true;
        assertDoesNotThrow(() -> fixture.service.deleteSession(7L, "session-1"));
        fixture.redis.unavailable = false;
        assertEquals("", fixture.service.getRecentMessages(7L, "session-1", 20));
    }

    @Test
    void invalidCountsDoNotTouchStorageAndInvalidScopeIsRejected() throws Exception
    {
        Fixture fixture = new Fixture();
        assertEquals("", fixture.service.getRecentMessages(7L, "session-1", 0));
        assertEquals("", fixture.service.getRecentMessages(7L, "session-1", -1));
        assertEquals(0, fixture.history.boundedQueries);
        assertThrows(ServiceException.class, () -> fixture.service.getRecentMessages(null, "session-1", 2));
        assertThrows(ServiceException.class, () -> fixture.service.getRecentMessages(7L, " ", 2));
    }

    @Test
    void corruptCacheFallsBackToDurableSessionHistory() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.history.add(7L, "session-1", "assistant", "durable");
        fixture.redis.lists.put("chat:v2:7:session-1", List.of(Map.of("invalid", true)));
        assertEquals("assistant: durable\n", fixture.service.getRecentMessages(7L, "session-1", 20));
    }

    @Test
    void recentSessionQueryIsScopedBoundedAndDeterministic() throws Exception
    {
        Configuration configuration = new Configuration();
        configuration.getTypeAliasRegistry().registerAlias("ConversationHistory", ConversationHistory.class);
        var resource = new ClassPathResource("mapper/system/ConversationHistoryMapper.xml");
        try (var stream = resource.getInputStream())
        {
            new XMLMapperBuilder(stream, configuration, resource.toString(), configuration.getSqlFragments()).parse();
        }
        assertTrue(configuration.hasStatement("com.ruoyi.system.mapper.ConversationHistoryMapper.selectRecentBySession"),
            "A bounded recent-by-session mapping is required");
        String sql = configuration.getMappedStatement(
            "com.ruoyi.system.mapper.ConversationHistoryMapper.selectRecentBySession")
            .getBoundSql(Map.of("userId", 7L, "sessionId", "session-1", "limit", 20)).getSql()
            .replaceAll("\\s+", " ").trim().toLowerCase(java.util.Locale.ROOT);
        assertTrue(sql.contains("where user_id = ? and session_id = ?"));
        assertTrue(sql.contains("order by create_time desc, id desc limit ?"));
    }

    private static String expectedRange(int from, int to)
    {
        StringBuilder text = new StringBuilder();
        for (int i = from; i < to; i++) text.append("user: message-").append(i).append('\n');
        return text.toString();
    }

    static void inject(Object target, String fieldName, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class Fixture
    {
        final HistoryStore history = new HistoryStore();
        final RecordingRedis redis = new RecordingRedis();
        final ConversationService service = new ConversationService();

        Fixture() throws Exception
        {
            inject(service, "historyMapper", history.mapper());
            inject(service, "redisCache", redis);
            inject(service, "sessionMapper", Proxy.newProxyInstance(ConversationSessionMapper.class.getClassLoader(),
                new Class<?>[] {ConversationSessionMapper.class}, (proxy, method, args) ->
                    method.getReturnType() == int.class ? 1 : List.of()));
        }
    }

    private static class HistoryStore
    {
        final List<ConversationHistory> rows = Collections.synchronizedList(new ArrayList<>());
        final AtomicLong sequence = new AtomicLong();
        int boundedQueries;
        int unboundedQueries;
        int lastLimit;
        Long lastUser;
        String lastSession;

        synchronized void add(Long user, String session, String role, String content)
        {
            ConversationHistory row = new ConversationHistory();
            row.setUserId(user);
            row.setSessionId(session);
            row.setRole(role);
            row.setContent(content);
            insert(row);
        }

        synchronized void insert(ConversationHistory row)
        {
            row.setId(sequence.incrementAndGet());
            row.setCreateTime(new Date(1000L * row.getId()));
            rows.add(row);
        }

        ConversationHistoryMapper mapper()
        {
            return (ConversationHistoryMapper) Proxy.newProxyInstance(ConversationHistoryMapper.class.getClassLoader(),
                new Class<?>[] {ConversationHistoryMapper.class}, (proxy, method, args) -> {
                    synchronized (this)
                    {
                        if ("insertHistory".equals(method.getName())) { insert((ConversationHistory) args[0]); return 1; }
                        if ("softDeleteSession".equals(method.getName()))
                        {
                            rows.removeIf(row -> args[0].equals(row.getUserId()) && args[1].equals(row.getSessionId()));
                            return 1;
                        }
                        if ("selectRecentBySession".equals(method.getName()))
                        {
                            boundedQueries++;
                            lastUser = (Long) args[0];
                            lastSession = (String) args[1];
                            lastLimit = (int) args[2];
                            return rows.stream().filter(row -> lastUser.equals(row.getUserId())
                                && lastSession.equals(row.getSessionId()))
                                .sorted(Comparator.comparing(ConversationHistory::getCreateTime)
                                    .thenComparing(ConversationHistory::getId).reversed())
                                .limit(lastLimit).toList();
                        }
                        if ("selectBySession".equals(method.getName())) { unboundedQueries++; return List.copyOf(rows); }
                        return method.getReturnType() == int.class ? 1 : List.of();
                    }
                });
        }
    }

    /** In-memory Redis boundary; this fake does not execute Lua. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static class RecordingRedis extends RedisCache
    {
        final Map<String, String> strings = new ConcurrentHashMap<>();
        final Map<String, List<Map<String, Object>>> lists = new ConcurrentHashMap<>();
        final List<String> deletedKeys = new ArrayList<>();
        volatile CountDownLatch legacyReadBarrier;
        boolean unavailable;
        int atomicWrites;
        int ttlSeconds;

        RecordingRedis()
        {
            redisTemplate = new RedisTemplate<String, Object>() {
                @Override
                public <T> T execute(RedisScript<T> script, RedisSerializer<?> argsSerializer,
                    RedisSerializer<T> resultSerializer, List<String> keys, Object... args)
                {
                    if (unavailable) throw new IllegalStateException("Redis unavailable");
                    assertEquals("20", new String(((RedisSerializer<Object>) argsSerializer).serialize(args[2]),
                        StandardCharsets.UTF_8), "Lua numeric arguments must not be JSON-quoted");
                    synchronized (RecordingRedis.this)
                    {
                        String key = keys.get(0);
                        Map<String, Map<String, Object>> byId = new java.util.HashMap<>();
                        for (Map<String, Object> entry : lists.getOrDefault(key, List.of()))
                            byId.put(String.valueOf(entry.get("id")), entry);
                        Map<String, Object> incoming = JSON.parseObject(String.valueOf(args[0]), Map.class);
                        byId.put(String.valueOf(incoming.get("id")), incoming);
                        for (Map entry : JSON.parseArray(String.valueOf(args[1]), Map.class))
                            byId.put(String.valueOf(entry.get("id")), entry);
                        List<Map<String, Object>> merged = new ArrayList<>(byId.values());
                        merged.sort(Comparator.<Map<String, Object>>comparingLong(entry -> ((Number) entry.get("timestamp")).longValue())
                            .thenComparingLong(entry -> Long.parseLong(String.valueOf(entry.get("id")))));
                        lists.put(key, new ArrayList<>(merged.subList(Math.max(0, merged.size() - 20), merged.size())));
                        ttlSeconds = Integer.parseInt(String.valueOf(args[3]));
                        atomicWrites++;
                        return (T) Long.valueOf(merged.size());
                    }
                }

                @Override public Boolean hasKey(String key) { return lists.containsKey(key); }
            };
        }

        @Override public Boolean hasKey(String key)
        {
            if (unavailable) throw new IllegalStateException("Redis unavailable");
            return lists.containsKey(key);
        }

        @Override public <T> List<T> getCacheList(String key)
        {
            if (unavailable) throw new IllegalStateException("Redis unavailable");
            return (List<T>) lists.getOrDefault(key, List.of());
        }

        @Override public <T> T getCacheObject(String key)
        {
            if (unavailable) throw new IllegalStateException("Redis unavailable");
            String snapshot = strings.get(key);
            CountDownLatch barrier = legacyReadBarrier;
            if (barrier != null && barrier.getCount() > 0)
            {
                barrier.countDown();
                try { assertTrue(barrier.await(3, TimeUnit.SECONDS)); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
            }
            return (T) snapshot;
        }

        @Override public <T> void setCacheObject(String key, T value, Integer timeout, TimeUnit unit)
        {
            strings.put(key, String.valueOf(value));
        }

        @Override public boolean deleteObject(String key)
        {
            if (unavailable) throw new IllegalStateException("Redis unavailable");
            deletedKeys.add(key);
            strings.remove(key);
            lists.remove(key);
            return true;
        }
    }
}
