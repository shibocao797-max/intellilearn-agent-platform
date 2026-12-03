package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Learning behavior log table learning_behavior_log Entity
 *
 * Record every learning behavior of users (View resources, Submit answer, Complete nodes, etc.),
 * for study report, Behavior analysis, Provide data for learning-outcome assessment.
 *
 * @author edu-agent
 */
public class LearningBehaviorLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private String actionType;
    private String targetType;
    private Long targetId;
    private String sessionId;
    private Integer durationSec;
    private String metadataJson;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    // ---- Constructor ----
    public LearningBehaviorLog() {}

    /**
     * Quick construction — Most commonly used Behavior record Scenario
     *
     * @param userId User ID
     * @param actionType Action type (VIEW_RESOURCE / ANSWER_QUIZ / COMPLETE_NODE / CONVERSATION etc.)
     * @param targetType Target type (resource / quiz / path_node / agent)
     * @param targetId Objective ID
     * @param sessionId Session ID(nullable)
     */
    public LearningBehaviorLog(Long userId, String actionType, String targetType,
                               Long targetId, String sessionId) {
        this.userId = userId;
        this.actionType = actionType;
        this.targetType = targetType;
        this.targetId = targetId;
        this.sessionId = sessionId;
        this.createTime = new Date();
    }

    // ---- getters/setters ----
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public Integer getDurationSec() { return durationSec; }
    public void setDurationSec(Integer durationSec) { this.durationSec = durationSec; }
    public String getMetadataJson() { return metadataJson; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }
    @Override
    public Date getCreateTime() { return createTime; }
    @Override
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId()).append("userId", getUserId())
            .append("actionType", getActionType()).append("targetId", getTargetId())
            .toString();
    }
}
