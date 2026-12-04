package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.core.redis.SecurityMutationFence;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Atomic session checks and persistent, transaction-owned security fences. */
@Component
public class SessionSecurityService implements SecurityMutationFence
{
    private static final Logger log = LoggerFactory.getLogger(SessionSecurityService.class);
    static final String POLICY_KEY = "security:fence:policy";
    static final String USER_PREFIX = "security:fence:user:";
    private static final int MAX_TARGETED_USERS = 256;
    private static final String CAPTURE = "local v=redis.call('GET',KEYS[1]); "
        + "if not v then redis.call('SET',KEYS[1],ARGV[1]); v=ARGV[1]; end; return v;";
    private static final String BEGIN = "for i,k in ipairs(KEYS) do local v=redis.call('GET',k); "
        + "if v and string.sub(v,1,2)~='a:' then return 0; end; end; "
        + "for i,k in ipairs(KEYS) do redis.call('SET',k,ARGV[1]); end; return 1;";
    private static final String FINISH = "for i,k in ipairs(KEYS) do "
        + "if redis.call('GET',k)~=ARGV[1] then return 0; end; end; "
        + "for i,k in ipairs(KEYS) do redis.call('SET',k,ARGV[2]); end; return 1;";
    private static final String READ = "local v=redis.call('GET',KEYS[1]); "
        + "if v and redis.call('GET',KEYS[2])==ARGV[1] and redis.call('GET',KEYS[3])==ARGV[2] "
        + "then return v; end; return nil;";
    private static final String WRITE = "if redis.call('GET',KEYS[2])~=ARGV[1] "
        + "or redis.call('GET',KEYS[3])~=ARGV[2] then return 0; end; "
        + "local exists=redis.call('EXISTS',KEYS[1]); "
        + "if (ARGV[5]=='refresh' and exists==0) or (ARGV[5]=='issue' and exists==1) then return 0; end; "
        + "redis.call('SET',KEYS[1],ARGV[3],'PX',ARGV[4]); return 1;";

    private final RedisCache cache;
    private final ThreadLocal<FenceContext> localMutation = new ThreadLocal<>();

    public SessionSecurityService(RedisCache cache)
    {
        this.cache = cache;
    }

    public String capturePolicyEpoch()
    {
        return capture(POLICY_KEY);
    }

    public String captureUserEpoch(Long userId)
    {
        return capture(userKey(userId));
    }

    private String capture(String key)
    {
        byte[] result = eval(CAPTURE, ReturnType.VALUE, List.of(key), bytes(activeEpoch()));
        String epoch = result == null ? null : new String(result, StandardCharsets.UTF_8);
        if (!active(epoch)) throw denied();
        return epoch;
    }

    public LoginUser readSession(String token)
    {
        if (token == null || token.isBlank()) return null;
        String key = CacheConstants.LOGIN_TOKEN_KEY + token;
        byte[] payload = template().execute((RedisCallback<byte[]>) connection -> connection.stringCommands().get(bytes(key)));
        if (payload == null) return null;
        Object value = serializer().deserialize(payload);
        if (!(value instanceof LoginUser user) || !hasSnapshot(user) || !token.equals(user.getToken())) return null;
        byte[] accepted = eval(READ, ReturnType.VALUE, sessionKeys(user),
            bytes(user.getSecurityUserEpoch()), bytes(user.getSecurityPolicyEpoch()));
        if (accepted == null) return null;
        Object current = serializer().deserialize(accepted);
        if (!(current instanceof LoginUser verified) || !token.equals(verified.getToken())
            || !Objects.equals(user.getUserId(), verified.getUserId())
            || !Objects.equals(user.getSecurityUserEpoch(), verified.getSecurityUserEpoch())
            || !Objects.equals(user.getSecurityPolicyEpoch(), verified.getSecurityPolicyEpoch())) return null;
        return verified;
    }

    public void issueSession(LoginUser user, long minutes)
    {
        writeSession(user, minutes, "issue");
    }

    public void refreshSession(LoginUser user, long minutes)
    {
        writeSession(user, minutes, "refresh");
    }

    private void writeSession(LoginUser user, long minutes, String mode)
    {
        if (!hasSnapshot(user) || user.getToken() == null || user.getToken().isBlank() || minutes <= 0) throw denied();
        Long accepted = eval(WRITE, ReturnType.INTEGER, sessionKeys(user),
            bytes(user.getSecurityUserEpoch()), bytes(user.getSecurityPolicyEpoch()), serializer().serialize(user),
            bytes(Long.toString(TimeUnit.MINUTES.toMillis(minutes))), bytes(mode));
        if (!Long.valueOf(1).equals(accepted)) throw denied();
    }

    @Override
    public Mutation beginUserMutation(Long... userIds)
    {
        if (userIds == null || userIds.length == 0) throw new IllegalArgumentException("User IDs are required");
        if (Arrays.stream(userIds).anyMatch(Objects::isNull)) throw new IllegalArgumentException("User IDs must not contain null");
        if (userIds.length > MAX_TARGETED_USERS) return beginPolicyMutation();
        List<String> keys = Arrays.stream(userIds).map(SessionSecurityService::userKey).distinct().sorted().toList();
        return begin(keys);
    }

    @Override
    public Mutation beginPolicyMutation()
    {
        return begin(List.of(POLICY_KEY));
    }

    private Mutation begin(List<String> keys)
    {
        boolean transactional = TransactionSynchronizationManager.isActualTransactionActive();
        if (transactional && !TransactionSynchronizationManager.isSynchronizationActive()) throw denied();
        FenceContext context = null;
        if (transactional)
        {
            for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations())
                if (synchronization instanceof FenceContext candidate && candidate.service() == this) context = candidate;
        }
        else context = localMutation.get();
        boolean created = context == null;
        if (created) context = new FenceContext(transactional);
        Set<String> existingKeys = context.keys;
        List<String> additional = keys.stream().filter(key -> !existingKeys.contains(key)).toList();
        if (existingKeys.contains(POLICY_KEY)) additional = List.of();
        else if (existingKeys.size() + additional.size() > MAX_TARGETED_USERS) additional = List.of(POLICY_KEY);
        if (!additional.isEmpty())
        {
            Long accepted = eval(BEGIN, ReturnType.INTEGER, additional, bytes(context.pending));
            if (!Long.valueOf(1).equals(accepted)) throw denied();
            context.keys.addAll(additional);
        }
        if (created)
        {
            if (transactional) TransactionSynchronizationManager.registerSynchronization(context);
            else localMutation.set(context);
        }
        context.depth++;
        FenceContext owned = context;
        return new Mutation()
        {
            private boolean closed;
            private boolean successful;
            @Override public void markSuccessful()
            {
                if (closed) throw new IllegalStateException("Security mutation is already closed");
                successful = true;
            }
            @Override public void close()
            {
                if (closed) return;
                closed = true;
                if (!successful) owned.unconfirmed = true;
                if (--owned.depth == 0 && !owned.transactional)
                {
                    localMutation.remove();
                    if (!owned.unconfirmed) finish(owned);
                    else log.error("Security mutation autocommit outcome is unconfirmed; pending fences require operator recovery (count={})", owned.keys.size());
                }
            }
        };
    }

    boolean finishOwned(List<String> keys, String pending)
    {
        Long result = eval(FINISH, ReturnType.INTEGER, keys, bytes(pending), bytes(activeEpoch()));
        return Long.valueOf(1).equals(result);
    }

    private void finish(FenceContext context)
    {
        try
        {
            if (!finishOwned(new ArrayList<>(context.keys), context.pending)) throw denied();
        }
        catch (RuntimeException failure)
        {
            log.error("Security fence completion failed; pending fences require operator recovery (count={}, failure={})",
                context.keys.size(), failure.getClass().getSimpleName());
            throw failure;
        }
    }

    private final class FenceContext implements TransactionSynchronization
    {
        private final boolean transactional;
        private final String pending = "p:" + UUID.randomUUID();
        private final Set<String> keys = new LinkedHashSet<>();
        private int depth;
        private boolean unconfirmed;

        private FenceContext(boolean transactional) { this.transactional = transactional; }
        private SessionSecurityService service() { return SessionSecurityService.this; }
        @Override public void afterCompletion(int status)
        {
            if (status == STATUS_COMMITTED || status == STATUS_ROLLED_BACK) finish(this);
            else log.error("Security mutation transaction outcome is unknown; pending fences require operator recovery (count={})", keys.size());
        }
    }

    private static List<String> sessionKeys(LoginUser user)
    {
        return List.of(CacheConstants.LOGIN_TOKEN_KEY + user.getToken(), userKey(user.getUserId()), POLICY_KEY);
    }

    private static String userKey(Long userId)
    {
        if (userId == null) throw new IllegalArgumentException("User ID is required");
        return USER_PREFIX + userId;
    }

    private static boolean hasSnapshot(LoginUser user)
    {
        return user != null && user.getUserId() != null && active(user.getSecurityUserEpoch()) && active(user.getSecurityPolicyEpoch());
    }

    private static boolean active(String epoch) { return epoch != null && epoch.startsWith("a:") && epoch.length() > 2; }
    private static String activeEpoch() { return "a:" + UUID.randomUUID(); }
    private static byte[] bytes(String value) { return value.getBytes(StandardCharsets.UTF_8); }
    private static CredentialsExpiredException denied() { return new CredentialsExpiredException("Authentication security state changed; sign in again"); }

    @SuppressWarnings("unchecked")
    private RedisSerializer<Object> serializer()
    {
        return (RedisSerializer<Object>) template().getValueSerializer();
    }

    @SuppressWarnings("unchecked")
    private RedisTemplate<Object,Object> template() { return (RedisTemplate<Object,Object>) cache.redisTemplate; }

    @SuppressWarnings("unchecked")
    private <T> T eval(String script, ReturnType type, List<String> keys, byte[]... arguments)
    {
        byte[][] values = new byte[keys.size() + arguments.length][];
        for (int i = 0; i < keys.size(); i++) values[i] = bytes(keys.get(i));
        System.arraycopy(arguments, 0, values, keys.size(), arguments.length);
        return template().execute((RedisCallback<T>) connection ->
            (T) connection.scriptingCommands().eval(bytes(script), type, keys.size(), values));
    }
}
