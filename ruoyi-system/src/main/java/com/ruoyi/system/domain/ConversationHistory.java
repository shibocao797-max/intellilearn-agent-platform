package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Conversation history table conversation_history Entity
 *
 * For full persistence of users and AI conversation history, per message (user/assistant #) Save one of each.
 * Isolation strategy: All queries must include user_id Conditions, Prevent cross-user data leakage.
 *
 * @author edu-agent
 */
public class ConversationHistory extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Primary key ID */
    private Long id;

    /** User ID (Association sys_user) */
    private Long userId;

    /** session ID (UUID) */
    private String sessionId;

    /** Role: user / assistant / system */
    private String role;

    /** Message content (complete text) */
    private String content;

    /** Intent type (RESOURCE_GEN / GENERAL_CHAT etc.) */
    private String intentType;

    /** extension Metadata JSON (Entity, Confidence, etc.) */
    private String metadataJson;

    /** Creation time (Message time) */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    // ===== getters/setters =====

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getIntentType() { return intentType; }
    public void setIntentType(String intentType) { this.intentType = intentType; }

    public String getMetadataJson() { return metadataJson; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }

    @Override
    public Date getCreateTime() { return createTime; }
    @Override
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("userId", getUserId())
            .append("sessionId", getSessionId())
            .append("role", getRole())
            .append("content", getContent())
            .append("intentType", getIntentType())
            .append("createTime", getCreateTime())
            .toString();
    }
}
