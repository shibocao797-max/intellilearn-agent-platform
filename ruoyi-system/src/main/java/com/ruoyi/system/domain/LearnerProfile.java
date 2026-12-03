package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Learner profile entity for the learner_profile table.
 *
 * Stores dynamic learner profiles with at least six dimensions in profile_json.
 * user_id is unique; the first write inserts a profile and subsequent writes replace it.
 *
 * @author edu-agent
 */
public class LearnerProfile extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Primary key ID */
    private Long id;

    /** User ID (Association sys_user, only) */
    private Long userId;

    /** complete Profile JSON (≥6 Dimensions) */
    private String profileJson;

    /** Profile version (Every update +1) */
    private Integer version;

    /** Number of extracted profile dimensions (target: at least six) */
    private Integer dimensionCount;

    /** Last profile extraction time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastExtractAt;

    /** Creation time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** Update time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    // ===== getters/setters =====

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getProfileJson() { return profileJson; }
    public void setProfileJson(String profileJson) { this.profileJson = profileJson; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public Integer getDimensionCount() { return dimensionCount; }
    public void setDimensionCount(Integer dimensionCount) { this.dimensionCount = dimensionCount; }

    public Date getLastExtractAt() { return lastExtractAt; }
    public void setLastExtractAt(Date lastExtractAt) { this.lastExtractAt = lastExtractAt; }

    @Override
    public Date getCreateTime() { return createTime; }
    @Override
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    @Override
    public Date getUpdateTime() { return updateTime; }
    @Override
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("userId", getUserId())
            .append("version", getVersion())
            .append("dimensionCount", getDimensionCount())
            .append("lastExtractAt", getLastExtractAt())
            .toString();
    }
}
