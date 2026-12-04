package com.ruoyi.framework.web.service;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.impl.SysUserServiceImpl;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static com.ruoyi.framework.web.service.TokenSessionRedisIntegrationTest.inject;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SessionSecurityTransactionTest
{
    @Test
    void activeTransactionWithoutCompletionSynchronizationCannotWrite() throws Exception
    {
        RedisCache cache = new RedisCache();
        cache.redisTemplate = new RedisTemplate<Object,Object>()
        {
            @Override
            @SuppressWarnings("unchecked")
            public <T> T execute(RedisCallback<T> action) { return (T) Long.valueOf(1); }
        };
        AtomicInteger writes = new AtomicInteger();
        SysUserMapper mapper = (SysUserMapper) Proxy.newProxyInstance(SysUserMapper.class.getClassLoader(),
            new Class<?>[] { SysUserMapper.class }, (proxy, method, args) -> { writes.incrementAndGet(); return 1; });
        SysUserServiceImpl users = new SysUserServiceImpl();
        inject(users, SysUserServiceImpl.class, "securityMutationFence", new SessionSecurityService(cache));
        inject(users, SysUserServiceImpl.class, "userMapper", mapper);
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try
        {
            assertThrows(RuntimeException.class, () -> users.resetUserPwd(700001L, "synthetic-new-hash"));
            assertEquals(0, writes.get(), "A transaction without a completion callback must stop before persistence");
        }
        finally
        {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }
}
