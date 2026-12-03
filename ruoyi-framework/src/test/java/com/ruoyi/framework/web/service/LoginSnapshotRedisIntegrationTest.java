package com.ruoyi.framework.web.service;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.service.ISysUserService;
import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.support.StaticMessageSource;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static com.ruoyi.framework.web.service.TokenSessionRedisIntegrationTest.inject;

@EnabledIfEnvironmentVariable(named = "SESSION_TEST_REDIS_PORT", matches = "[0-9]+")
class LoginSnapshotRedisIntegrationTest
{
    private enum DuringRead { USERNAME_LOOKUP, AUTHORITATIVE_ACCOUNT, PERMISSIONS }

    @TestFactory
    Stream<DynamicTest> loginBindsFencesBeforeEveryAuthoritativeSecurityRead()
    {
        return Stream.of(DuringRead.values()).map(stage -> DynamicTest.dynamicTest(stage.name(), () -> {
            try (var f = new TokenSessionRedisIntegrationTest.Fixture())
            {
                f.snapshot(700001L);
                UserDetailsServiceImpl login = new UserDetailsServiceImpl();
                ISysUserService accounts = (ISysUserService) Proxy.newProxyInstance(ISysUserService.class.getClassLoader(),
                    new Class<?>[] {ISysUserService.class}, (proxy, method, args) -> {
                        if ("selectUserByUserName".equals(method.getName()) && stage == DuringRead.USERNAME_LOOKUP)
                            try (var mutation = f.security.beginPolicyMutation()) { }
                        if ("selectUserById".equals(method.getName()) && stage == DuringRead.AUTHORITATIVE_ACCOUNT)
                            try (var mutation = f.security.beginUserMutation(700001L)) { }
                        return account();
                    });
                inject(login, UserDetailsServiceImpl.class, "userService", accounts);
                inject(login, UserDetailsServiceImpl.class, "sessionSecurity", f.security);
                inject(login, UserDetailsServiceImpl.class, "passwordService", new SysPasswordService() {
                    @Override public void validate(SysUser user) { }
                });
                inject(login, UserDetailsServiceImpl.class, "permissionService", new SysPermissionService() {
                    @Override public Set<String> getMenuPermission(SysUser user)
                    {
                        if (stage == DuringRead.PERMISSIONS) try (var mutation = f.security.beginPolicyMutation()) { }
                        return Set.of("system:user:query");
                    }
                });
                LoginUser captured = (LoginUser) login.loadUserByUsername("fixture-user");
                assertThrows(RuntimeException.class, () -> f.tokens.createToken(captured),
                    "A security mutation during a login read must make the final atomic issuance fail");
                assertNull(f.template.opsForValue().get(f.key(captured)));
            }
        }));
    }

    @Test
    void authoritativeRereadRejectsAnAccountDisabledAfterUsernameLookup() throws Exception
    {
        try (var f = new TokenSessionRedisIntegrationTest.Fixture())
        {
            f.snapshot(700001L);
            UserDetailsServiceImpl login = new UserDetailsServiceImpl();
            ISysUserService accounts = (ISysUserService) Proxy.newProxyInstance(ISysUserService.class.getClassLoader(),
                new Class<?>[] {ISysUserService.class}, (proxy, method, args) -> {
                    SysUser user = account();
                    if ("selectUserById".equals(method.getName())) user.setStatus("1");
                    return user;
                });
            inject(login, UserDetailsServiceImpl.class, "userService", accounts);
            inject(login, UserDetailsServiceImpl.class, "sessionSecurity", f.security);
            var beanFactoryField = SpringUtils.class.getDeclaredField("beanFactory");
            beanFactoryField.setAccessible(true);
            Object previous = beanFactoryField.get(null);
            try
            {
                StaticMessageSource messages = new StaticMessageSource();
                messages.addMessage("user.blocked", Locale.getDefault(), "Account disabled");
                DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
                beans.registerSingleton("messageSource", messages);
                new SpringUtils().postProcessBeanFactory(beans);
                assertThrows(ServiceException.class, () -> login.loadUserByUsername("fixture-user"));
            }
            finally { beanFactoryField.set(null, previous); }
        }
    }

    private static SysUser account()
    {
        SysUser user = new SysUser(700001L);
        user.setUserName("fixture-user");
        user.setPassword("synthetic-hash");
        user.setDeptId(103L);
        user.setStatus("0");
        user.setDelFlag("0");
        return user;
    }
}
