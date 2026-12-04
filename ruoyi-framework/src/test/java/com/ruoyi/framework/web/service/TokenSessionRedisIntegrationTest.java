package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.framework.config.RedisConfig;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import io.lettuce.core.resource.ClientResources;
import io.lettuce.core.resource.NettyCustomizer;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises only an explicitly selected disposable loopback Redis. */
@EnabledIfEnvironmentVariable(named = "SESSION_TEST_REDIS_PORT", matches = "[0-9]+")
class TokenSessionRedisIntegrationTest
{
    @Test
    void refreshOfReadCopyCannotResurrectLoggedOutSession() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser login = f.validSession(700001L);
            var executor = Executors.newSingleThreadExecutor();
            CountDownLatch read = new CountDownLatch(1);
            CountDownLatch loggedOut = new CountDownLatch(1);
            try
            {
                var refresh = executor.submit(() -> {
                    LoginUser copy = f.security.readSession(login.getToken());
                    read.countDown();
                    assertTrue(loggedOut.await(5, TimeUnit.SECONDS));
                    assertThrows(RuntimeException.class, () -> f.tokens.refreshToken(copy));
                    return null;
                });
                assertTrue(read.await(5, TimeUnit.SECONDS));
                f.tokens.delLoginUser(login.getToken());
                loggedOut.countDown();
                refresh.get(10, TimeUnit.SECONDS);
                assertNull(f.cache.getCacheObject(f.key(login)), "A late refresh must require an existing session");
            }
            finally
            {
                loggedOut.countDown();
                executor.shutdownNow();
                assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
            }
        }
    }

    @Test
    void cachedSessionWithoutSecuritySnapshotsRequiresNewLogin() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser legacy = f.legacySession();
            assertNull(f.tokens.getLoginUser(f.request(legacy)), "An upgrade must reject legacy cached authentication");
        }
    }

    @Test
    void targetedPendingFenceDeniesBothSessionsAndPreservesOtherUsers() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser a1 = f.validSession(700001L);
            LoginUser a2 = f.validSession(700001L);
            LoginUser b1 = f.validSession(700002L);
            try (var mutation = f.security.beginUserMutation(700001L))
            {
                assertNull(f.security.readSession(a1.getToken()));
                assertNull(f.security.readSession(a2.getToken()));
                assertThrows(RuntimeException.class, () -> f.security.refreshSession(a1, 30));
                assertThrows(RuntimeException.class, () -> f.security.captureUserEpoch(700001L));
                assertNotNull(f.security.readSession(b1.getToken()));
                assertEquals(-1L, f.strings.getExpire(SessionSecurityService.USER_PREFIX + 700001L));
                mutation.markSuccessful();
            }
            assertNull(f.security.readSession(a1.getToken()));
            assertNotEquals("a:user-700001-before", f.security.captureUserEpoch(700001L));
            assertNotNull(f.security.readSession(b1.getToken()));
        }
    }

    @Test
    void capturedLoginCannotIssueAfterCompletedMutation() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser captured = f.snapshot(700001L);
            try (var mutation = f.security.beginUserMutation(700001L))
            {
                assertThrows(RuntimeException.class, () -> f.tokens.createToken(captured));
                mutation.markSuccessful();
            }
            assertThrows(RuntimeException.class, () -> f.tokens.createToken(captured));
            assertNull(f.template.opsForValue().get(f.key(captured)));
        }
    }

    @Test
    void wrongOwnerCannotBeginOrCompleteAnotherMutation() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser login = f.validSession(700001L);
            SessionSecurityService other = new SessionSecurityService(f.cache);
            try (var mutation = f.security.beginUserMutation(700001L))
            {
                String pending = f.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L);
                assertThrows(RuntimeException.class, () -> other.beginUserMutation(700001L));
                assertFalse(other.finishOwned(List.of(SessionSecurityService.USER_PREFIX + 700001L), "p:wrong-owner"));
                assertEquals(pending, f.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L));
                assertNull(other.readSession(login.getToken()));
                mutation.markSuccessful();
            }
            assertNull(other.readSession(login.getToken()));
        }
    }

    @Test
    void globalPendingFenceDeniesAllAccountsAndMissingFenceFailsClosed() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser a = f.validSession(700001L);
            LoginUser b = f.validSession(700002L);
            try (var mutation = f.security.beginPolicyMutation())
            {
                assertNull(f.security.readSession(a.getToken()));
                assertNull(f.security.readSession(b.getToken()));
                assertThrows(RuntimeException.class, f.security::capturePolicyEpoch);
                mutation.markSuccessful();
            }
            assertNull(f.security.readSession(a.getToken()));
            f.strings.delete(SessionSecurityService.USER_PREFIX + 700002L);
            assertThrows(RuntimeException.class, () -> f.tokens.setLoginUser(b));
            assertNull(f.security.readSession(b.getToken()));
        }
    }

    @Test
    void productionSerializerAndLuaPreserveSnapshotAndExpiryWithoutResurrection() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser login = f.validSession(700001L);
            LoginUser stored = (LoginUser) f.template.opsForValue().get(f.key(login));
            assertEquals("a:user-700001-before", stored.getSecurityUserEpoch());
            assertEquals("a:policy-before", stored.getSecurityPolicyEpoch());
            assertEquals(Set.of("system:user:query"), stored.getPermissions());
            assertTrue(f.template.getExpire(f.key(login), TimeUnit.SECONDS) > 1700L);
            f.template.expire(f.key(login), 0, TimeUnit.MILLISECONDS);
            assertThrows(RuntimeException.class, () -> f.tokens.setLoginUser(stored));
            assertNull(f.template.opsForValue().get(f.key(login)));
        }
    }

    @Test
    void transactionRollbackRotatesInsteadOfRestoringOldEpoch() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser login = f.validSession(700001L);
            RecordingTransactions transactions = new RecordingTransactions();
            new TransactionTemplate(transactions).execute(status -> {
                try (var mutation = f.security.beginUserMutation(700001L))
                {
                    assertNull(f.security.readSession(login.getToken()));
                    status.setRollbackOnly();
                }
                assertNull(f.security.readSession(login.getToken()), "Close must not clear a transactional pending fence");
                return null;
            });
            assertEquals(1, transactions.rollbacks.get());
            assertNotEquals("a:user-700001-before", f.security.captureUserEpoch(700001L));
            assertNull(f.security.readSession(login.getToken()));
        }
    }

    @Test
    void failedCompletionAfterDatabaseCommitLeavesPendingAndDeniesAuthentication() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser login = f.validSession(700001L);
            SessionSecurityService failedFinish = new SessionSecurityService(f.cache) {
                @Override boolean finishOwned(List<String> keys, String owner) { throw new IllegalStateException("Simulated completion outage"); }
            };
            RecordingTransactions transactions = new RecordingTransactions();
            new TransactionTemplate(transactions).execute(status -> {
                try (var mutation = failedFinish.beginUserMutation(700001L)) { return 1; }
            });
            assertEquals(1, transactions.commits.get());
            assertTrue(f.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L).startsWith("p:"));
            assertEquals(-1L, f.strings.getExpire(SessionSecurityService.USER_PREFIX + 700001L));
            assertNull(f.security.readSession(login.getToken()));
            assertThrows(RuntimeException.class, () -> f.security.refreshSession(login, 30));
        }
    }

    @Test
    void unknownTransactionOutcomeKeepsPendingForOperatorRecovery() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser login = f.validSession(700001L);
            TransactionSynchronizationManager.initSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(true);
            try
            {
                try (var mutation = f.security.beginUserMutation(700001L)) { }
                for (var synchronization : TransactionSynchronizationManager.getSynchronizations())
                    synchronization.afterCompletion(TransactionSynchronization.STATUS_UNKNOWN);
                assertTrue(f.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L).startsWith("p:"));
                assertNull(f.security.readSession(login.getToken()));
            }
            finally
            {
                TransactionSynchronizationManager.setActualTransactionActive(false);
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    @Test
    void oversizedUserBatchUsesBoundedGlobalFence() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser other = f.validSession(700002L);
            Long[] users = java.util.stream.LongStream.range(810000L, 810257L).boxed().toArray(Long[]::new);
            for (long id : users) f.keys.add(SessionSecurityService.USER_PREFIX + id);
            try (var mutation = f.security.beginUserMutation(users))
            {
                assertNull(f.security.readSession(other.getToken()), "A large batch must use one global policy fence");
                assertTrue(f.strings.opsForValue().get(SessionSecurityService.POLICY_KEY).startsWith("p:"));
                mutation.markSuccessful();
            }
        }
    }

    @Test
    void unacknowledgedScopeRetainsPendingWithoutLeakingItsThreadContext() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser a = f.validSession(700001L);
            f.validSession(700002L);
            try (var mutation = f.security.beginUserMutation(700001L)) { }
            assertTrue(f.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L).startsWith("p:"));
            assertNull(f.security.readSession(a.getToken()));
            assertThrows(RuntimeException.class, () -> f.validSession(700001L));
            try (var mutation = f.security.beginUserMutation(700002L)) { mutation.markSuccessful(); }
            assertNotNull(f.security.readSession(f.validSession(700002L).getToken()),
                "An uncertain completed scope must not contaminate the thread's next independent operation");
            assertThrows(RuntimeException.class, () -> f.validSession(700001L));
        }
    }

    @Test
    void caughtNestedFailurePoisonsEveryOwnedNontransactionalFence() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            f.validSession(700001L);
            f.validSession(700002L);
            try (var outer = f.security.beginUserMutation(700001L))
            {
                assertThrows(IllegalStateException.class, () -> {
                    try (var inner = f.security.beginUserMutation(700002L))
                    {
                        throw new IllegalStateException("Synthetic uncertain write");
                    }
                });
                outer.markSuccessful();
            }
            for (long id : new long[] {700001L, 700002L})
            {
                assertTrue(f.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + id).startsWith("p:"));
                assertThrows(RuntimeException.class, () -> f.validSession(id));
            }
        }
    }

    @Test
    void acknowledgedNestedScopesRemainPendingUntilTheirOwnerCompletes() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser a = f.validSession(700001L);
            LoginUser b = f.validSession(700002L);
            try (var outer = f.security.beginUserMutation(700001L))
            {
                try (var inner = f.security.beginUserMutation(700002L)) { inner.markSuccessful(); }
                assertNull(f.security.readSession(a.getToken()));
                assertNull(f.security.readSession(b.getToken()));
                assertThrows(RuntimeException.class, () -> f.validSession(700002L));
                outer.markSuccessful();
            }
            assertNull(f.security.readSession(a.getToken()));
            assertNull(f.security.readSession(b.getToken()));
            assertNotNull(f.security.readSession(f.validSession(700001L).getToken()));
            assertNotNull(f.security.readSession(f.validSession(700002L).getToken()));
        }
    }

    @Test
    void concurrentNormalRefreshDoesNotRejectValidSessionRead() throws Exception
    {
        try (Fixture f = new Fixture())
        {
            LoginUser login = f.validSession(700001L);
            CountDownLatch initialRead = new CountDownLatch(1);
            CountDownLatch refreshed = new CountDownLatch(1);
            AtomicBoolean intercepted = new AtomicBoolean();
            RedisTemplate<Object,Object> barrier = new RedisTemplate<>() {
                @Override public <T> T execute(RedisCallback<T> action)
                {
                    T result = f.template.execute(action);
                    if (result instanceof byte[] && intercepted.compareAndSet(false, true))
                    {
                        initialRead.countDown();
                        try { assertTrue(refreshed.await(5, TimeUnit.SECONDS)); }
                        catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); throw new IllegalStateException(interrupted); }
                    }
                    return result;
                }
            };
            barrier.setValueSerializer(f.template.getValueSerializer());
            f.cache.redisTemplate = barrier;
            var executor = Executors.newSingleThreadExecutor();
            try
            {
                var read = executor.submit(() -> f.security.readSession(login.getToken()));
                assertTrue(initialRead.await(5, TimeUnit.SECONDS));
                login.getUser().setNickName("updated-profile");
                f.tokens.setLoginUser(login);
                refreshed.countDown();
                LoginUser accepted = read.get(10, TimeUnit.SECONDS);
                assertNotNull(accepted, "A normal session refresh must not cause a false logout");
                assertEquals("updated-profile", accepted.getUser().getNickName());
            }
            finally
            {
                refreshed.countDown();
                executor.shutdownNow();
                assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
            }
        }
    }

    static final class Fixture implements AutoCloseable
    {
        static final String SECRET = "session-test-secret-0123456789012345678901234567890123456789";
        final LettuceConnectionFactory factory;
        final ClientResources clientResources;
        final RedisTemplate<Object, Object> template;
        final RedisCache cache = new RedisCache();
        final SessionSecurityService security;
        final StringRedisTemplate strings;
        final TokenService tokens = new TokenService() { @Override public void setUserAgent(LoginUser user) { } };
        final List<Object> keys = new ArrayList<>();

        Fixture() throws Exception
        {
            int port = Integer.parseInt(System.getenv("SESSION_TEST_REDIS_PORT"));
            assertTrue(port >= 1024 && port <= 65535);
            clientResources = ClientResources.builder()
                .nettyCustomizer(new NettyCustomizer() {
                    @Override public void afterBootstrapInitialized(io.netty.bootstrap.Bootstrap bootstrap)
                    {
                        bootstrap.localAddress(new InetSocketAddress("127.0.0.1", 0));
                    }
                }).build();
            LettuceClientConfiguration clientConfiguration = LettuceClientConfiguration.builder()
                .clientResources(clientResources).build();
            factory = new LettuceConnectionFactory(new RedisStandaloneConfiguration("127.0.0.1", port), clientConfiguration);
            factory.afterPropertiesSet();
            factory.start();
            template = new RedisConfig().redisTemplate(factory);
            cache.redisTemplate = template;
            strings = new StringRedisTemplate(factory);
            security = new SessionSecurityService(cache);
            inject(tokens, TokenService.class, "sessionSecurity", security);
            inject(tokens, TokenService.class, "redisCache", cache);
            inject(tokens, TokenService.class, "header", "Authorization");
            inject(tokens, TokenService.class, "secret", SECRET);
            inject(tokens, TokenService.class, "expireTime", 30);
        }

        LoginUser legacySession()
        {
            SysUser user = new SysUser(700001L);
            user.setUserName("session-test");
            LoginUser login = new LoginUser(700001L, 103L, user, Set.of("system:user:query"));
            login.setToken(UUID.randomUUID().toString());
            login.setLoginTime(1700000000000L);
            login.setExpireTime(1700001800000L);
            keys.add(key(login));
            template.opsForValue().set(key(login), login, 30, TimeUnit.MINUTES);
            return login;
        }

        LoginUser snapshot(long id)
        {
            String userKey = SessionSecurityService.USER_PREFIX + id;
            if (!keys.contains(userKey))
            {
                keys.add(userKey);
                strings.opsForValue().set(userKey, "a:user-" + id + "-before");
            }
            if (!keys.contains(SessionSecurityService.POLICY_KEY))
            {
                keys.add(SessionSecurityService.POLICY_KEY);
                strings.opsForValue().set(SessionSecurityService.POLICY_KEY, "a:policy-before");
            }
            SysUser user = new SysUser(id);
            user.setUserName("user-" + id);
            LoginUser login = new LoginUser(id, 103L, user, Set.of("system:user:query"));
            login.setSecurityUserEpoch(security.captureUserEpoch(id));
            login.setSecurityPolicyEpoch(security.capturePolicyEpoch());
            return login;
        }

        LoginUser validSession(long id)
        {
            LoginUser login = snapshot(id);
            tokens.createToken(login);
            keys.add(key(login));
            return login;
        }

        HttpServletRequest request(LoginUser login)
        {
            String jwt = Jwts.builder().setClaims(Map.of(Constants.LOGIN_USER_KEY, login.getToken()))
                .signWith(SignatureAlgorithm.HS512, SECRET).compact();
            return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
                new Class<?>[] { HttpServletRequest.class }, (proxy, method, args) ->
                    "getHeader".equals(method.getName()) ? "Bearer " + jwt : null);
        }

        String key(LoginUser user) { return CacheConstants.LOGIN_TOKEN_KEY + user.getToken(); }

        @Override public void close()
        {
            try { template.delete(keys); } finally { factory.destroy(); clientResources.shutdown(); }
        }
    }

    static final class RecordingTransactions extends AbstractPlatformTransactionManager
    {
        final AtomicInteger commits = new AtomicInteger();
        final AtomicInteger rollbacks = new AtomicInteger();
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) { }
        @Override protected void doCommit(DefaultTransactionStatus status) { commits.incrementAndGet(); }
        @Override protected void doRollback(DefaultTransactionStatus status) { rollbacks.incrementAndGet(); }
    }

    static void inject(Object target, Class<?> type, String name, Object value) throws ReflectiveOperationException
    {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
