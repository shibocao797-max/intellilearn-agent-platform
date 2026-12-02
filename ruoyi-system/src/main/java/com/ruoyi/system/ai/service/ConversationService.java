package com.ruoyi.system.ai.service;

import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ConversationHistory;
import com.ruoyi.system.domain.ConversationSession;
import com.ruoyi.system.mapper.ConversationHistoryMapper;
import com.ruoyi.system.mapper.ConversationSessionMapper;
import com.alibaba.fastjson2.JSON;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.GenericToStringSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对话历史 Service — Redis 短期记忆 + MySQL 全量持久化
 *
 * 两层架构:
 * - Redis: 最近 20 条消息，TTL 1 天，用于 LLM 上下文注入
 * - MySQL: 全量永久存储，用于历史回看、画像抽取、数据分析
 *
 * 隔离策略: 所有查询带 user_id 条件，session_id 不跨用户暴露。
 *
 * @author edu-agent
 */
@Service
public class ConversationService {

    private static final Logger log = LoggerFactory.getLogger(ConversationService.class);

    /** Redis 短期记忆条数上限（超过后截断为最近 N 条） */
    private static final int REDIS_MAX_MSG = 20;

    /** Versioned list keys never collide with legacy JSON string keys. */
    private static final String REDIS_KEY_PREFIX = "chat:v2:";

    private static final String LEGACY_REDIS_KEY_PREFIX = "chat:";

    /** Redis TTL: 1 天自动过期，单位秒 */
    private static final int REDIS_TTL_SECONDS = 86400;

    private static final int MAX_SESSION_ID_LENGTH = 64;

    private static final int SESSION_ID_CREATE_ATTEMPTS = 5;

    private static final int MAX_DIRTY_CACHE_SESSIONS = 1024;

    private final Map<String, Long> dirtyCacheSessions = new ConcurrentHashMap<>();

    private volatile long bypassCacheUntil;

    private static final StringRedisSerializer CACHE_SCRIPT_ARGUMENTS = new StringRedisSerializer();

    // Merge a bounded durable snapshot with concurrent appends before trimming atomically.
    private static final DefaultRedisScript<Long> APPEND_MESSAGE_SCRIPT = new DefaultRedisScript<>("""
        local messages = {}
        local function merge(message)
            messages[message.id] = message
        end
        for _, raw in ipairs(redis.call('LRANGE', KEYS[1], 0, -1)) do
            merge(cjson.decode(raw))
        end
        merge(cjson.decode(ARGV[1]))
        for _, message in ipairs(cjson.decode(ARGV[2])) do
            merge(message)
        end
        local ordered = {}
        for _, message in pairs(messages) do table.insert(ordered, message) end
        table.sort(ordered, function(a, b)
            if a.timestamp ~= b.timestamp then return a.timestamp < b.timestamp end
            if string.len(a.id) ~= string.len(b.id) then return string.len(a.id) < string.len(b.id) end
            return a.id < b.id
        end)
        redis.call('DEL', KEYS[1])
        local first = math.max(1, #ordered - tonumber(ARGV[3]) + 1)
        for i = first, #ordered do redis.call('RPUSH', KEYS[1], cjson.encode(ordered[i])) end
        redis.call('LTRIM', KEYS[1], -tonumber(ARGV[3]), -1)
        redis.call('EXPIRE', KEYS[1], tonumber(ARGV[4]))
        return redis.call('LLEN', KEYS[1])
        """, Long.class);

    @Autowired
    private ConversationHistoryMapper historyMapper;

    @Autowired
    private ConversationSessionMapper sessionMapper;

    @Autowired
    private RedisCache redisCache;

    /**
     * 保存一条消息 — 双写 MySQL（全量）+ Redis（短期记忆）
     *
     * @param userId     用户 ID
     * @param sessionId  会话 ID
     * @param role       角色: user / assistant / system
     * @param content    消息内容
     * @param intentType 意图类型（可为 null）
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveMessage(Long userId, String sessionId, String role,
                            String content, String intentType) {
        saveMessage(userId, sessionId, role, content, intentType, null);
    }

    /** Persist only public attachment metadata; storage paths and extracted text never enter history metadata. */
    @Transactional(rollbackFor = Exception.class)
    public void saveUserMessageWithAttachments(Long userId, String sessionId, String content,
                                               List<Map<String, Object>> attachments) {
        ConversationHistory ch = new ConversationHistory();
        ch.setUserId(userId);
        ch.setRole("user");
        ch.setContent(content == null ? "" : content);
        if (attachments != null && !attachments.isEmpty()) {
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("attachments", attachments);
            ch.setMetadataJson(JSON.toJSONString(metadata));
        }
        ch.setCreateTime(new Date());
        persistMessage(userId, sessionId, ch);
    }

    /**
     * 保存一条消息（含资源数据）— assistant 消息时将生成的资源列表序列化到 metadata_json，
     * 供历史会话回看时恢复资源卡片。
     *
     * @param resources 生成的资源列表（仅 assistant 角色需要，user/system 传 null）
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveMessage(Long userId, String sessionId, String role,
                            String content, String intentType,
                            List<Map<String, Object>> resources) {
        ConversationHistory ch = new ConversationHistory();
        ch.setUserId(userId);
        ch.setRole(role);
        ch.setContent(content);
        ch.setIntentType(intentType);

        // 将资源数据序列化到 metadata_json（历史会话回看时恢复资源卡片）
        if (resources != null && !resources.isEmpty()) {
            try {
                ch.setMetadataJson(JSON.toJSONString(resources));
            } catch (Exception e) {
                log.warn("资源数据序列化失败（不阻塞主流程）: {}", e.getMessage());
            }
        }

        ch.setCreateTime(new Date());
        persistMessage(userId, sessionId, ch);
    }

    private void persistMessage(Long userId, String sessionId, ConversationHistory history) {
        String normalizedSessionId = requiredSessionId(sessionId);
        ensureSessionExists(userId, normalizedSessionId);
        history.setSessionId(normalizedSessionId);
        historyMapper.insertHistory(history);
        sessionMapper.updateAfterMessage(userId, normalizedSessionId,
                history.getRole(), history.getContent());
        appendRedisMessageAfterCommit(userId, normalizedSessionId, history);
    }

    private void appendRedisMessageAfterCommit(Long userId, String sessionId, ConversationHistory history) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            appendRedisMessage(userId, sessionId, history);
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("Spring transaction is active without synchronization; Redis chat cache update skipped");
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                appendRedisMessage(userId, sessionId, history);
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void appendRedisMessage(Long userId, String sessionId, ConversationHistory history) {
        String redisKey = REDIS_KEY_PREFIX + userId + ":" + sessionId;
        try {
            List<Map<String, Object>> recent = recentDurableMessages(userId, sessionId, REDIS_MAX_MSG);
            // Script arguments are raw strings, not the template's JSON-quoted string encoding.
            redisCache.redisTemplate.execute(APPEND_MESSAGE_SCRIPT, CACHE_SCRIPT_ARGUMENTS,
                    new GenericToStringSerializer<>(Long.class), List.of(redisKey), JSON.toJSONString(cacheMessage(history)),
                    JSON.toJSONString(recent), String.valueOf(REDIS_MAX_MSG), String.valueOf(REDIS_TTL_SECONDS));
        } catch (Exception e) {
            markCacheDirty(redisKey);
            try {
                redisCache.deleteObject(redisKey);
            } catch (Exception ignored) {
                // Reads on this instance bypass a possibly stale key until its original TTL has elapsed.
            }
            log.warn("Redis conversation cache write failed; durable history remains available: key={}, error={}",
                    redisKey, e.getMessage());
        }
    }

    private synchronized void markCacheDirty(String redisKey) {
        long now = System.currentTimeMillis();
        dirtyCacheSessions.entrySet().removeIf(entry -> entry.getValue() <= now);
        long expires = now + REDIS_TTL_SECONDS * 1000L;
        if (dirtyCacheSessions.size() < MAX_DIRTY_CACHE_SESSIONS || dirtyCacheSessions.containsKey(redisKey)) {
            dirtyCacheSessions.put(redisKey, expires);
        } else {
            // A broad outage must not grow process-local repair state without a bound.
            bypassCacheUntil = expires;
        }
    }

    private boolean mustBypassCache(String redisKey) {
        long now = System.currentTimeMillis();
        Long expires = dirtyCacheSessions.get(redisKey);
        if (expires != null && expires <= now) {
            dirtyCacheSessions.remove(redisKey, expires);
            expires = null;
        }
        return bypassCacheUntil > now || expires != null;
    }

    private Map<String, Object> cacheMessage(ConversationHistory history) {
        Map<String, Object> message = new LinkedHashMap<>();
        // String IDs avoid Lua/cjson precision loss for large database identifiers.
        message.put("id", String.valueOf(history.getId()));
        message.put("role", history.getRole());
        message.put("content", history.getContent() == null ? "" : history.getContent());
        message.put("timestamp", history.getCreateTime() == null ? 0L : history.getCreateTime().getTime());
        return message;
    }

    private List<Map<String, Object>> recentDurableMessages(Long userId, String sessionId, int limit) {
        List<ConversationHistory> recent = historyMapper.selectRecentBySession(userId, sessionId, limit);
        List<Map<String, Object>> messages = new ArrayList<>();
        if (recent != null) {
            for (int i = recent.size() - 1; i >= 0; i--) messages.add(cacheMessage(recent.get(i)));
        }
        return messages;
    }

    /**
     * 获取指定会话的完整消息列表（从 MySQL 全量查询）
     *
     * @param sessionId 会话 ID
     * @return 消息列表（含 resources 字段，从 metadata_json 反序列化）
     */
    public List<Map<String, Object>> getMessages(Long userId, String sessionId) {
        requireUserId(userId);
        List<ConversationHistory> list = historyMapper.selectBySession(userId, requiredSessionId(sessionId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (ConversationHistory ch : list) {
            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("userId", ch.getUserId());
            msg.put("sessionId", ch.getSessionId());
            msg.put("role", ch.getRole());
            msg.put("content", ch.getContent());
            msg.put("intentType", ch.getIntentType());
            msg.put("createTime", ch.getCreateTime() != null ? ch.getCreateTime().toString() : "");

            // 从 metadata_json 反序列化资源列表（历史会话资源卡片恢复）
            String metadataJson = ch.getMetadataJson();
            if (metadataJson != null && !metadataJson.isEmpty()) {
                try {
                    Object metadata = JSON.parse(metadataJson);
                    if (metadata instanceof com.alibaba.fastjson2.JSONObject object && object.containsKey("attachments")) {
                        msg.put("attachments", object.getJSONArray("attachments"));
                        msg.put("resources", List.of());
                    } else {
                        msg.put("resources", JSON.parseArray(metadataJson));
                    }
                } catch (Exception e) {
                    msg.put("resources", List.of());
                }
            } else {
                msg.put("resources", List.of());
            }

            result.add(msg);
        }
        return result;
    }

    /** Return durable empty sessions together with legacy history-only sessions. */
    public List<Map<String, Object>> getSessions(Long userId) {
        requireUserId(userId);
        return sessionMapper.selectSessionsByUser(userId);
    }

    /**
     * 获取指定用户最近 N 轮的对话摘要文本（供画像抽取使用）
     *
     * 从 MySQL 查询最近消息，截取前 200 字符防止 prompt 过长。
     */
    public String getRecentContext(Long userId, int rounds) {
        List<ConversationHistory> list = historyMapper.selectRecentByUser(userId, rounds * 2);
        List<String> lines = new ArrayList<>();
        // selectRecentByUser 按时间倒序，需要反转以获得时间升序
        Collections.reverse(list);
        for (ConversationHistory ch : list) {
            String content = ch.getContent();
            if (content != null && content.length() > 200) {
                content = content.substring(0, 200) + "...";
            }
            lines.add(ch.getRole() + ": " + content);
        }
        return String.join("\n", lines);
    }

    /**
     * 从 Redis 获取指定会话的最近 N 条消息（格式化文本，供 Agent prompt 注入）
     *
     * 用于 TextReplyAgent 等需要多轮上下文的场景。
     * 从当前 session 的 Redis 短期记忆中读取，不跨 session 混杂。
     */
    public String getRecentMessages(Long userId, String sessionId, int count) {
        requireUserId(userId);
        String normalizedSessionId = requiredSessionId(sessionId);
        if (count <= 0) return "";
        int limit = Math.min(count, REDIS_MAX_MSG);
        String redisKey = REDIS_KEY_PREFIX + userId + ":" + normalizedSessionId;
        if (mustBypassCache(redisKey)) {
            return formatRecentMessages(recentDurableMessages(userId, normalizedSessionId, limit), limit);
        }
        try {
            List<Map<String, Object>> messages = redisCache.getCacheList(redisKey);
            if (messages != null && !messages.isEmpty()) {
                return formatRecentMessages(messages, limit);
            }
        } catch (Exception e) {
            log.warn("Redis conversation cache read failed; falling back to durable history: key={}, error={}",
                    redisKey, e.getMessage());
        }
        return formatRecentMessages(recentDurableMessages(userId, normalizedSessionId, limit), limit);
    }

    private String formatRecentMessages(List<Map<String, Object>> messages, int limit) {
        StringBuilder text = new StringBuilder();
        for (int i = Math.max(0, messages.size() - limit); i < messages.size(); i++) {
            Map<String, Object> message = messages.get(i);
            if (!(message.get("role") instanceof String) || !(message.get("content") instanceof String)) {
                throw new IllegalStateException("Invalid conversation cache entry");
            }
            text.append(message.get("role")).append(": ").append(message.get("content")).append('\n');
        }
        return text.toString();
    }

    /**
     * 获取用户跨所有会话的最近消息摘要（供新会话/TextReplyAgent 注入长期记忆）
     *
     * 与 getRecentContext() 的区别：
     * - getRecentContext() 用于画像抽取，消息截断 200 字符
     * - 本方法用于 TextReplyAgent，保留较完整内容，帮助 AI 在新会话中"记住"之前的学习主题
     *
     * @param userId       用户 ID
     * @param maxMessages  最大消息条数（建议 ≤ 10）
     * @return 格式化文本摘要，无记录时返回空字符串
     */
    public String getRecentCrossSessionContext(Long userId, int maxMessages) {
        List<ConversationHistory> list = historyMapper.selectRecentByUser(userId, maxMessages);
        if (list == null || list.isEmpty()) return "";
        // 按时间升序排列
        java.util.Collections.reverse(list);
        StringBuilder sb = new StringBuilder();
        sb.append("该学生近期学习动态（跨所有会话）：\n");
        for (ConversationHistory ch : list) {
            // 只取 user 消息（代表提问主题），避免 AI 回复过长
            if (!"user".equals(ch.getRole())) continue;
            String content = ch.getContent();
            if (content == null || content.isBlank()) continue;
            // 保留前 150 字符作为主题摘要
            if (content.length() > 150) {
                content = content.substring(0, 150) + "...";
            }
            sb.append("- ").append(content).append("\n");
        }
        return sb.toString();
    }

    /**
     * 生成新的会话 ID（8 位 UUID）
     */
    public String newSessionId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /** Create and persist a new empty session for the current user. */
    @Transactional(rollbackFor = Exception.class)
    public String createSession(Long userId) {
        requireUserId(userId);
        for (int attempt = 0; attempt < SESSION_ID_CREATE_ATTEMPTS; attempt++) {
            String sessionId = newSessionId();
            ConversationSession session = newSession(userId, sessionId);
            if (sessionMapper.insertIfAbsent(session) == 1) {
                return sessionId;
            }
        }
        throw new ServiceException("Unable to allocate a unique conversation session");
    }

    /** Delete the owned session and all owned messages in one database transaction. */
    @Transactional(rollbackFor = Exception.class)
    public int deleteSession(Long userId, String sessionId) {
        requireUserId(userId);
        String normalizedSessionId = requiredSessionId(sessionId);
        int sessionRows = sessionMapper.deleteByUserAndSession(userId, normalizedSessionId);
        int messageRows = historyMapper.softDeleteSession(userId, normalizedSessionId);
        evictRedisAfterCommit(userId, normalizedSessionId);
        return sessionRows + messageRows;
    }

    private void ensureSessionExists(Long userId, String sessionId) {
        requireUserId(userId);
        sessionMapper.insertIfAbsent(newSession(userId, sessionId));
    }

    private ConversationSession newSession(Long userId, String sessionId) {
        ConversationSession session = new ConversationSession();
        session.setUserId(userId);
        session.setSessionId(sessionId);
        return session;
    }

    private void requireUserId(Long userId) {
        if (userId == null) {
            throw new ServiceException("userId cannot be empty");
        }
    }

    private String requiredSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new ServiceException("sessionId cannot be empty");
        }
        String normalized = sessionId.trim();
        if (normalized.length() > MAX_SESSION_ID_LENGTH) {
            throw new ServiceException("sessionId is too long");
        }
        return normalized;
    }

    private void evictRedisAfterCommit(Long userId, String sessionId) {
        Runnable eviction = () -> {
            for (String prefix : List.of(LEGACY_REDIS_KEY_PREFIX, REDIS_KEY_PREFIX)) {
                try {
                    redisCache.deleteObject(prefix + userId + ":" + sessionId);
                } catch (Exception e) {
                    if (REDIS_KEY_PREFIX.equals(prefix)) {
                        markCacheDirty(prefix + userId + ":" + sessionId);
                    }
                    log.warn("Redis conversation cache eviction failed: error={}", e.getMessage());
                }
            }
        };
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            eviction.run();
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("Spring transaction is active without synchronization; Redis chat cache eviction skipped");
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eviction.run();
            }
        });
    }

    // ===== 兼容旧方法（保留签名，内部委托给新方法） =====

    /**
     * @deprecated 使用 getMessages(Long userId, String sessionId) 替代
     */
    @Deprecated
    public List<Map<String, Object>> getMessages(String sessionId) {
        // 兼容旧代码：sessionId 不在内存中就无法查询，
        // 旧代码中此方法已极少被直接调用（Controller 通过 userId 调用新签名）
        log.warn("调用了已过时的 getMessages(sessionId)，返回空列表。请使用 getMessages(userId, sessionId)");
        return List.of();
    }
}
