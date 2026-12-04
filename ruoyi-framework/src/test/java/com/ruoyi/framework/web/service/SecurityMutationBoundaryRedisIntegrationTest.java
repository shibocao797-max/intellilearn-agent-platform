package com.ruoyi.framework.web.service;

import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.system.domain.SysUserRole;
import com.ruoyi.system.mapper.SysMenuMapper;
import com.ruoyi.system.mapper.SysPostMapper;
import com.ruoyi.system.mapper.SysRoleDeptMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysRoleMenuMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.SysUserPostMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.impl.SysMenuServiceImpl;
import com.ruoyi.system.service.impl.SysRoleServiceImpl;
import com.ruoyi.system.service.impl.SysUserServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.*;
import static com.ruoyi.framework.web.service.TokenSessionRedisIntegrationTest.inject;

/** Runs real service entry points and Redis fences; the external mapper boundary records synthetic writes. */
@EnabledIfEnvironmentVariable(named = "SESSION_TEST_REDIS_PORT", matches = "[0-9]+")
class SecurityMutationBoundaryRedisIntegrationTest
{
    private record Boundary(String name, boolean policy, boolean batch, Consumer<Fixture> operation) { }

    private static Stream<Boundary> boundaries()
    {
        return Stream.of(
            new Boundary("update user and self-invoked membership helper", false, false, f -> f.users.updateUser(f.user())),
            new Boundary("disable user", false, false, f -> f.users.updateUserStatus(f.user())),
            new Boundary("admin reset password", false, false, f -> f.users.resetPwd(f.user())),
            new Boundary("self reset password", false, false, f -> f.users.resetUserPwd(700001L, "synthetic-new-hash")),
            new Boundary("replace user roles", false, false, f -> f.users.insertUserAuth(700001L, new Long[] {2L})),
            new Boundary("membership helper by entity", false, false, f -> f.users.insertUserRole(f.user())),
            new Boundary("membership helper by ID", false, false, f -> f.users.insertUserRole(700001L, new Long[] {2L})),
            new Boundary("delete user", false, false, f -> f.users.deleteUserById(700001L)),
            new Boundary("delete users in batch", false, true, f -> f.users.deleteUserByIds(new Long[] {700001L,700002L})),
            new Boundary("import existing users", true, false, f -> f.users.importUser(List.of(f.user()), true, "test-operator")),
            new Boundary("create role", true, false, f -> f.roles.insertRole(f.role())),
            new Boundary("edit role and self-invoked menu helper", true, false, f -> f.roles.updateRole(f.role())),
            new Boundary("disable role", true, false, f -> f.roles.updateRoleStatus(f.role())),
            new Boundary("edit role data scope and department helper", true, false, f -> f.roles.authDataScope(f.role())),
            new Boundary("role menu helper", true, false, f -> f.roles.insertRoleMenu(f.role())),
            new Boundary("role department helper", true, false, f -> f.roles.insertRoleDept(f.role())),
            new Boundary("delete role", true, false, f -> f.roles.deleteRoleById(2L)),
            new Boundary("delete roles in batch", true, false, f -> f.roles.deleteRoleByIds(new Long[] {2L})),
            new Boundary("revoke member", false, false, f -> { SysUserRole link = new SysUserRole(); link.setUserId(700001L); link.setRoleId(2L); f.roles.deleteAuthUser(link); }),
            new Boundary("revoke members in batch", false, true, f -> f.roles.deleteAuthUsers(2L, new Long[] {700001L,700002L})),
            new Boundary("grant members in batch", false, true, f -> f.roles.insertAuthUsers(2L, new Long[] {700001L,700002L})),
            new Boundary("create menu permission", true, false, f -> f.menus.insertMenu(new SysMenu())),
            new Boundary("edit menu permission or status", true, false, f -> f.menus.updateMenu(new SysMenu())),
            new Boundary("delete menu permission", true, false, f -> f.menus.deleteMenuById(10L)),
            new Boundary("registration default-role assignment", false, false, f -> {
                SysRegisterService registration = new SysRegisterService();
                try
                {
                    inject(registration, SysRegisterService.class, "userService", f.users);
                    var assign = SysRegisterService.class.getDeclaredMethod("assignDefaultRole", Long.class);
                    assign.setAccessible(true);
                    assign.invoke(registration, 700001L);
                }
                catch (ReflectiveOperationException error)
                {
                    if (error.getCause() instanceof RuntimeException cause) throw cause;
                    throw new IllegalStateException(error);
                }
            })
        );
    }

    @TestFactory
    Stream<DynamicTest> actualMutationEntryPointsEstablishPendingBeforeMapperWrites()
    {
        return boundaries().map(boundary -> DynamicTest.dynamicTest(boundary.name(), () -> {
            try (Fixture f = new Fixture(boundary))
            {
                boundary.operation().accept(f);
                assertTrue(f.writes.get() > 0, "The real service must reach the synthetic persistence boundary");
                assertNull(f.redis.security.readSession(f.a.getToken()));
                if (boundary.policy() || boundary.batch()) assertNull(f.redis.security.readSession(f.b.getToken()));
                else assertNotNull(f.redis.security.readSession(f.b.getToken()));
                assertNotNull(f.redis.security.capturePolicyEpoch());
                assertNotNull(f.redis.security.captureUserEpoch(700001L));
                assertNotNull(f.redis.security.readSession(f.redis.validSession(700001L).getToken()),
                    "A successful direct/helper boundary must allow a fresh session");
            }
        }));
    }

    @TestFactory
    Stream<DynamicTest> nontransactionalMapperFailuresKeepEveryActualBoundaryPending()
    {
        return boundaries().map(boundary -> DynamicTest.dynamicTest(boundary.name(), () -> {
            try (Fixture f = new Fixture(boundary))
            {
                f.failWrite = true;
                assertThrows(RuntimeException.class, () -> boundary.operation().accept(f));
                assertTrue(f.writes.get() > 0, "The actual persistence boundary must be reached before failure");
                String key = boundary.policy() ? SessionSecurityService.POLICY_KEY : SessionSecurityService.USER_PREFIX + 700001L;
                assertTrue(f.redis.strings.opsForValue().get(key).startsWith("p:"),
                    "An exceptional autocommit outcome is not confirmed completion");
                assertEquals(-1L, f.redis.strings.getExpire(key), "Uncertain outcomes must not reopen on a timeout");
                assertNull(f.redis.security.readSession(f.a.getToken()));
                assertThrows(RuntimeException.class, () -> f.redis.security.refreshSession(f.a, 30));
                assertThrows(RuntimeException.class, () -> f.redis.validSession(700001L));
                if (boundary.policy() || boundary.batch()) assertNull(f.redis.security.readSession(f.b.getToken()));
                else assertNotNull(f.redis.security.readSession(f.b.getToken()));
            }
        }));
    }

    @TestFactory
    Stream<DynamicTest> redisBeginFailurePreventsEveryProtectedMapperWrite()
    {
        return boundaries().map(boundary -> DynamicTest.dynamicTest(boundary.name(), () -> {
            try (Fixture f = new Fixture(boundary))
            {
                f.redis.cache.redisTemplate = new RedisTemplate<Object,Object>() {
                    @Override public <T> T execute(RedisCallback<T> action) { throw new IllegalStateException("Simulated Redis begin outage"); }
                };
                assertThrows(RuntimeException.class, () -> boundary.operation().accept(f));
                assertEquals(0, f.writes.get(), "A failed Redis begin must stop before any protected persistence write");
            }
        }));
    }

    @Test
    void emptyImportRejectsBeforeGlobalInvalidation() throws Exception
    {
        try (Fixture f = new Fixture(new Boundary("empty import", true, false, ignored -> { })))
        {
            assertThrows(RuntimeException.class, () -> f.users.importUser(List.of(), false, "test-operator"));
            assertEquals(0, f.writes.get());
            assertNotNull(f.redis.security.readSession(f.a.getToken()));
            assertNotNull(f.redis.security.readSession(f.b.getToken()));
        }
    }

    @Test
    void duplicateImportReportDoesNotLeaveGlobalAuthenticationPending() throws Exception
    {
        try (Fixture f = new Fixture(new Boundary("duplicate import", true, false, ignored -> { })))
        {
            assertThrows(RuntimeException.class, () -> f.users.importUser(List.of(f.user()), false, "test-operator"));
            assertEquals(0, f.writes.get());
            assertNotNull(f.redis.security.capturePolicyEpoch());
            assertNotNull(f.redis.security.readSession(f.redis.validSession(700001L).getToken()));
        }
    }

    @Test
    void invalidImportRowPreservesPreviousSuccessfulWritesAndAllowsFreshLogin() throws Exception
    {
        try (Fixture f = new Fixture(new Boundary("partial import validation", true, false, ignored -> { })))
        {
            SysUser invalid = f.user();
            invalid.setUserName("x".repeat(40));
            assertThrows(RuntimeException.class, () -> f.users.importUser(List.of(f.user(), invalid), true, "test-operator"));
            assertEquals(1, f.writes.get(), "The earlier accepted row must retain existing partial-import behavior");
            assertNull(f.redis.security.readSession(f.a.getToken()));
            assertNotNull(f.redis.security.capturePolicyEpoch());
            assertNotNull(f.redis.security.readSession(f.redis.validSession(700001L).getToken()));
        }
    }

    @Test
    void caughtImportWriteFailureKeepsGlobalPendingAfterLaterSuccessfulRow() throws Exception
    {
        try (Fixture f = new Fixture(new Boundary("partial import persistence failure", true, false, ignored -> { })))
        {
            f.failWriteNumber = 1;
            assertThrows(RuntimeException.class, () -> f.users.importUser(List.of(f.user(), f.user()), true, "test-operator"));
            assertEquals(2, f.writes.get());
            assertTrue(f.redis.strings.opsForValue().get(SessionSecurityService.POLICY_KEY).startsWith("p:"));
            assertNull(f.redis.security.readSession(f.a.getToken()));
            assertThrows(RuntimeException.class, () -> f.redis.validSession(700001L));
        }
    }

    @Test
    void failedNewUserImportKeepsGlobalPending() throws Exception
    {
        try (Fixture f = new Fixture(new Boundary("new-user import failure", true, false, ignored -> { })))
        {
            f.importNewUsers = true;
            f.failWrite = true;
            assertThrows(RuntimeException.class, () -> f.users.importUser(List.of(f.user()), false, "test-operator"));
            assertEquals(1, f.writes.get());
            assertTrue(f.redis.strings.opsForValue().get(SessionSecurityService.POLICY_KEY).startsWith("p:"));
            assertThrows(RuntimeException.class, () -> f.redis.validSession(700001L));
        }
    }

    @Test
    void synchronizationOnlyCompletionCannotConfirmAutocommitPasswordFailure() throws Exception
    {
        Boundary boundary = new Boundary("synchronization-only password failure", false, false, f -> { });
        try (Fixture f = new Fixture(boundary))
        {
            TransactionSynchronizationManager.initSynchronization();
            try
            {
                f.failWrite = true;
                assertThrows(IllegalStateException.class, () -> f.users.resetPwd(f.user()));
                for (var synchronization : TransactionSynchronizationManager.getSynchronizations())
                    synchronization.afterCompletion(org.springframework.transaction.support.TransactionSynchronization.STATUS_COMMITTED);
                assertTrue(f.redis.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L).startsWith("p:"));
                assertNull(f.redis.security.readSession(f.a.getToken()));
                assertThrows(RuntimeException.class, () -> f.redis.validSession(700001L));
            }
            finally { TransactionSynchronizationManager.clearSynchronization(); }
        }
    }

    @Test
    void springTransactionalProxyKeepsSelfInvokedMembershipFencedUntilCommit() throws Exception
    {
        Boundary boundary = new Boundary("transactional grant", false, false, f -> { });
        try (Fixture f = new Fixture(boundary))
        {
            BoundaryTransactions transactions = new BoundaryTransactions(f);
            ISysUserService proxy = transactional(f.users, transactions);
            proxy.insertUserAuth(700001L, new Long[] {2L});
            assertEquals(1, transactions.commits.get());
            assertEquals(0, transactions.rollbacks.get());
            assertEquals(2, f.writes.get());
            assertFalse(f.redis.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L).startsWith("p:"));
            assertNull(f.redis.security.readSession(f.a.getToken()));
            assertNotNull(f.redis.security.readSession(f.b.getToken()));
        }
    }

    @Test
    void springTransactionalProxyRollsBackAndRotatesAfterMapperFailure() throws Exception
    {
        Boundary boundary = new Boundary("transactional grant failure", false, false, f -> { });
        try (Fixture f = new Fixture(boundary))
        {
            BoundaryTransactions transactions = new BoundaryTransactions(f);
            ISysUserService proxy = transactional(f.users, transactions);
            f.failWrite = true;
            assertThrows(IllegalStateException.class, () -> proxy.insertUserAuth(700001L, new Long[] {2L}));
            assertEquals(0, transactions.commits.get());
            assertEquals(1, transactions.rollbacks.get());
            assertFalse(f.redis.strings.opsForValue().get(SessionSecurityService.USER_PREFIX + 700001L).startsWith("p:"));
            assertNull(f.redis.security.readSession(f.a.getToken()));
        }
    }

    @SuppressWarnings("deprecation")
    private static ISysUserService transactional(SysUserServiceImpl target, BoundaryTransactions transactions)
    {
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
        return (ISysUserService) factory.getProxy();
    }

    private static final class BoundaryTransactions extends AbstractPlatformTransactionManager
    {
        final Fixture fixture;
        final AtomicInteger commits = new AtomicInteger();
        final AtomicInteger rollbacks = new AtomicInteger();
        BoundaryTransactions(Fixture fixture) { this.fixture = fixture; }
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) { }
        @Override protected void doCommit(DefaultTransactionStatus status)
        {
            assertNull(fixture.redis.security.readSession(fixture.a.getToken()), "The pending fence must survive through the actual proxy commit callback");
            commits.incrementAndGet();
        }
        @Override protected void doRollback(DefaultTransactionStatus status)
        {
            assertNull(fixture.redis.security.readSession(fixture.a.getToken()), "The pending fence must survive through the actual proxy rollback callback");
            rollbacks.incrementAndGet();
        }
    }

    private static final class Fixture implements AutoCloseable
    {
        final TokenSessionRedisIntegrationTest.Fixture redis = new TokenSessionRedisIntegrationTest.Fixture();
        final SysUserServiceImpl users = new SysUserServiceImpl();
        final SysRoleServiceImpl roles = new SysRoleServiceImpl();
        final SysMenuServiceImpl menus = new SysMenuServiceImpl();
        final AtomicInteger writes = new AtomicInteger();
        final ValidatorFactory validation = Validation.buildDefaultValidatorFactory();
        final Boundary boundary;
        final LoginUser a;
        final LoginUser b;
        boolean failWrite;
        int failWriteNumber;
        boolean importNewUsers;

        Fixture(Boundary boundary) throws Exception
        {
            this.boundary = boundary;
            a = redis.validSession(700001L);
            b = redis.validSession(700002L);
            LoginUser admin = new LoginUser(1L, 103L, new SysUser(1L), Set.of("*:*:*"));
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(admin, null, List.of()));
            inject(users, SysUserServiceImpl.class, "securityMutationFence", redis.security);
            inject(users, SysUserServiceImpl.class, "userMapper", mapper(SysUserMapper.class));
            inject(users, SysUserServiceImpl.class, "roleMapper", mapper(SysRoleMapper.class));
            inject(users, SysUserServiceImpl.class, "postMapper", mapper(SysPostMapper.class));
            inject(users, SysUserServiceImpl.class, "userRoleMapper", mapper(SysUserRoleMapper.class));
            inject(users, SysUserServiceImpl.class, "userPostMapper", mapper(SysUserPostMapper.class));
            inject(users, SysUserServiceImpl.class, "validator", validation.getValidator());
            inject(users, SysUserServiceImpl.class, "configService", mapper(ISysConfigService.class));
            inject(users, SysUserServiceImpl.class, "deptService", mapper(ISysDeptService.class));
            inject(roles, SysRoleServiceImpl.class, "securityMutationFence", redis.security);
            inject(roles, SysRoleServiceImpl.class, "roleMapper", mapper(SysRoleMapper.class));
            inject(roles, SysRoleServiceImpl.class, "userRoleMapper", mapper(SysUserRoleMapper.class));
            inject(roles, SysRoleServiceImpl.class, "roleMenuMapper", mapper(SysRoleMenuMapper.class));
            inject(roles, SysRoleServiceImpl.class, "roleDeptMapper", mapper(SysRoleDeptMapper.class));
            inject(menus, SysMenuServiceImpl.class, "securityMutationFence", redis.security);
            inject(menus, SysMenuServiceImpl.class, "menuMapper", mapper(SysMenuMapper.class));
        }

        SysUser user()
        {
            SysUser user = new SysUser(700001L);
            user.setUserName("fixture-user");
            user.setNickName("Fixture user");
            user.setDeptId(103L);
            user.setPassword("synthetic-new-hash");
            user.setStatus("1");
            user.setRoleIds(new Long[] {2L});
            user.setPostIds(new Long[] {2L});
            return user;
        }

        SysRole role()
        {
            SysRole role = new SysRole(2L);
            role.setRoleName("fixture-role");
            role.setMenuIds(new Long[] {10L});
            role.setDeptIds(new Long[] {103L});
            return role;
        }

        @SuppressWarnings("unchecked")
        <T> T mapper(Class<T> type)
        {
            return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> {
                String name = method.getName();
                if (name.matches("(insert|update|delete|reset|batch).*"))
                {
                    writes.incrementAndGet();
                    assertNull(redis.security.readSession(a.getToken()), "User A must be fenced before the persistence write");
                    if (boundary.policy() || boundary.batch()) assertNull(redis.security.readSession(b.getToken()));
                    else assertNotNull(redis.security.readSession(b.getToken()));
                    if (failWrite || writes.get() == failWriteNumber) throw new IllegalStateException("Synthetic mapper failure");
                    return method.getReturnType() == void.class ? null : 1;
                }
                if (importNewUsers && "selectUserByUserName".equals(name)) return null;
                if (method.getReturnType() == SysUser.class) return user();
                if (method.getReturnType() == SysRole.class) return role();
                if (method.getReturnType() == String.class) return "synthetic-config";
                if (method.getReturnType() == int.class) return 0;
                if (method.getReturnType() == boolean.class) return true;
                if (method.getReturnType() == List.class) return List.of();
                return null;
            });
        }

        @Override public void close()
        {
            SecurityContextHolder.clearContext();
            validation.close();
            redis.close();
        }
    }
}
