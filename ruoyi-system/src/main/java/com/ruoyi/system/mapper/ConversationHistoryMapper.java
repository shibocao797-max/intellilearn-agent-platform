package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.ConversationHistory;

/**
 * Conversation history table Mapper Interface
 *
 * Support: Single insertion, Query history by session, Aggregate session list by user, Soft-delete a session.
 *
 * @author edu-agent
 */
public interface ConversationHistoryMapper
{
    /**
     * Insert a conversation record (for full persistence)
     *
     * @param history Conversation record
     * @return Number of rows inserted
     */
    public int insertHistory(ConversationHistory history);

    /**
     * Query all messages of the specified conversation (ascending by time)
     *
     * @param userId User ID (Isolation key)
     * @param sessionId session ID
     * @return Message list
     */
    public List<ConversationHistory> selectBySession(Long userId, String sessionId);

    /** Return at most limit owned session messages, newest first with deterministic ties. */
    public List<ConversationHistory> selectRecentBySession(Long userId, String sessionId, int limit);

    public int existsByUserAndSession(Long userId, String sessionId);

    /**
     * Query the list of all sessions of the user (Aggregation: session_id + Last active time + Number of messages + Abstract)
     *
     * @param userId User ID
     * @return Session summary list
     */
    public List<Map<String, Object>> selectSessionsByUser(Long userId);

    /**
     * According to User ID Query the latest N messages (For profile extraction and similar workflows)
     *
     * @param userId User ID
     * @param limit Number of items limit
     * @return Message list
     */
    public List<ConversationHistory> selectRecentByUser(Long userId, int limit);

    /**
     * Soft delete all messages under the specified session (Mark for deletion, No physical deletion yet)
     *
     * @param userId User ID (Isolation key)
     * @param sessionId session ID
     * @return Delete the number of rows
     */
    public int softDeleteSession(Long userId, String sessionId);
}
