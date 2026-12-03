package com.ruoyi.system.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Recommended resource table edu_resource
 *
 * @author ruoyi
 */
public class EduResource extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Primary key ID */
    private Long id;

    /** Resource title */
    private String title;

    /** Resource introduction */
    private String description;

    /** Cover image URL */
    private String coverUrl;

    /** Resources Type: video/image/article/code/mindmap */
    private String type;

    /** Source: internal/bilibili/youtube/other */
    private String source;

    /** External Link Address */
    private String sourceUrl;

    /** Bilibili BV identifier */
    private String bvid;

    /** Duration /reading Time description */
    private String duration;

    /** Tags */
    private String tag;

    /** Card icon emoji */
    private String icon;

    /** Card header background color */
    private String headerColor;

    /** Sort weight (Larger values appear earlier) */
    private Integer sortOrder;

    /** Status: 0= Published 1= Unpublished */
    private String status;

    /** User ID (NULL= Recommended resources on the management side, Not NULL= A users AI Generate resources) */
    private Long userId;

    /** Resource text content (Rich text /code/markdown, Not videoType use) */
    private String content;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    @NotBlank(message = "Resource title must not be blank")
    @Size(min = 0, max = 200, message = "Resource title must not exceed 200 characters")
    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    @Size(min = 0, max = 500, message = "Resource description must not exceed 500 characters")
    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public String getCoverUrl()
    {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl)
    {
        this.coverUrl = coverUrl;
    }

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }

    public String getSource()
    {
        return source;
    }

    public void setSource(String source)
    {
        this.source = source;
    }

    public String getSourceUrl()
    {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl)
    {
        this.sourceUrl = sourceUrl;
    }

    public String getBvid()
    {
        return bvid;
    }

    public void setBvid(String bvid)
    {
        this.bvid = bvid;
    }

    public String getDuration()
    {
        return duration;
    }

    public void setDuration(String duration)
    {
        this.duration = duration;
    }

    public String getTag()
    {
        return tag;
    }

    public void setTag(String tag)
    {
        this.tag = tag;
    }

    public String getIcon()
    {
        return icon;
    }

    public void setIcon(String icon)
    {
        this.icon = icon;
    }

    public String getHeaderColor()
    {
        return headerColor;
    }

    public void setHeaderColor(String headerColor)
    {
        this.headerColor = headerColor;
    }

    public Integer getSortOrder()
    {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder)
    {
        this.sortOrder = sortOrder;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("title", getTitle())
            .append("description", getDescription())
            .append("coverUrl", getCoverUrl())
            .append("type", getType())
            .append("source", getSource())
            .append("sourceUrl", getSourceUrl())
            .append("bvid", getBvid())
            .append("duration", getDuration())
            .append("tag", getTag())
            .append("icon", getIcon())
            .append("headerColor", getHeaderColor())
            .append("sortOrder", getSortOrder())
            .append("status", getStatus())
            .append("userId", getUserId())
            .append("content", getContent())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
