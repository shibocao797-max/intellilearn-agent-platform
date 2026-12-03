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
 * Conversation history service: Redis short-term memory and full MySQL persistence.
 *
 * Two-layer architecture:
 * - Redis: Latest 20 messages, 1-day TTL, for LLM context injection
 * - MySQL: Complete permanent storage for history, profile extraction, and analytics
 *
 * Isolation: every query includes user_id, and session_id is not exposed across users.
 *
 * @author edu-agent
 */
@Service
public class ConversationService {

    private static final Logger log = LoggerFactory.getLogger(ConversationService.class);

    /** Redis Maximum short-term messages; retain the latest N when exceeded */
    private static final int REDIS_MAX_MSG = 20;

    /** Versioned list keys never collide with legacy JSON string keys. */
    private static final String REDIS_KEY_PREFIX = "chat:v2:";

    private static final String LEGACY_REDIS_KEY_PREFIX = "chat:";

    /** Redis TTL: Expires after 1 day; specified in seconds */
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
     * Save a message to both MySQL (full history) and Redis (short-term memory).
     *
     * @param userId     User ID
     * @param sessionId  Session ID
     * @param role       Role: user / assistant / system
     * @param content    Message content
     * @param intentType Intent type(nullable)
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
     * Save a message with resources; serialize generated assistant resources into metadata_json
     * to restore resource cards when viewing history.
     *
     * @param resources Generated resource list (assistant only; pass null for user/system)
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

        // Serialize resource data into metadata_json to restore cards from history.
        if (resources != null && !resources.isEmpty()) {
            try {
                ch.setMetadataJson(JSON.toJSONString(resources));
            } catch (Exception e) {
                log.warn("Resource serialization failed (main workflow is not blocked): {}", e.getMessage());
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
     * Get the complete session message list from MySQL.
     *
     * @param sessionId Session ID
     * @return Message list including resources deserialized from metadata_json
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

            // Deserialize resources from metadata_json to restore historical resource cards.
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
     * Get a summary of the user's latest N conversation turns for profile extraction.
     *
     * Query recent MySQL messages and truncate each to 200 characters to bound prompt length.
     */
    public String getRecentContext(Long userId, int rounds) {
        List<ConversationHistory> list = historyMapper.selectRecentByUser(userId, rounds * 2);
        List<String> lines = new ArrayList<>();
        // selectRecentByUser returns newest first; reverse for chronological order.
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
     * Get the session's latest N Redis messages as formatted agent prompt context.
     *
     * Used by TextReplyAgent and other multi-turn context consumers.
     * Read only the current session's Redis memory; do not mix sessions.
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
     * Get recent cross-session message summaries for long-term memory in new sessions and TextReplyAgent.
     *
     * Differences from getRecentContext()：
     * - getRecentContext() used for profile extraction, truncating messages to 200 characters.
     * - This method retains more content for TextReplyAgent to recall earlier learning topics in a new session.
     *
     * @param userId       User ID
     * @param maxMessages  Maximum messages (recommended: at most 10)
     * @return Formatted summary, or an empty string when no records exist
     */
    public String getRecentCrossSessionContext(Long userId, int maxMessages) {
        List<ConversationHistory> list = historyMapper.selectRecentByUser(userId, maxMessages);
        if (list == null || list.isEmpty()) return "";
        // Sort chronologically.
        java.util.Collections.reverse(list);
        StringBuilder sb = new StringBuilder();
        sb.append("Recent student learning activity across all sessions:\n");
        for (ConversationHistory ch : list) {
            // Use only user messages as question topics to avoid lengthy AI replies.
            if (!"user".equals(ch.getRole())) continue;
            String content = ch.getContent();
            if (content == null || content.isBlank()) continue;
            // Keep the first 150 characters as the topic summary.
            if (content.length() > 150) {
                content = content.substring(0, 150) + "...";
            }
            sb.append("- ").append(content).append("\n");
        }
        return sb.toString();
    }

    /**
     * Generate a new session ID (8 UUID characters).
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

    // ===== Legacy compatibility methods preserving signatures and delegating internally =====

    /**
     * @deprecated Use getMessages(Long userId, String sessionId) instead.
     */
    @Deprecated
    public List<Map<String, Object>> getMessages(String sessionId) {
        // Legacy compatibility: sessionId alone cannot query messages outside memory;
        // direct calls are rare because controllers use the new userId-based signature.
        log.warn("Deprecated getMessages(sessionId) called; returning an empty list. Use getMessages(userId, sessionId)");
        return List.of();
    }
}
