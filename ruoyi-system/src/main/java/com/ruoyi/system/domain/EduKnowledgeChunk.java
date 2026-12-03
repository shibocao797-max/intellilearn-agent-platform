package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * Educational knowledge chunk table edu_knowledge_chunk
 *
 * @author edu-agent
 */
public class EduKnowledgeChunk extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Primary key ID */
    private Long id;

    /** Knowledge Title */
    private String title;

    /** Discipline */
    private String subject;

    /** Applicable level */
    private String gradeLevel;

    /** SourceType: textbook/official_doc/course_note/manual */
    private String sourceType;

    /** Source Name */
    private String sourceName;

    /** SourceLink */
    private String sourceUrl;

    /** Chunk content */
    private String chunkText;

    /** Chunk index */
    private Integer chunkIndex;

    /** Tags */
    private String tags;

    /** Trust level: high/medium/low */
    private String trustLevel;

    /** Content Hash */
    private String contentHash;

    /** Status: 0= Enabled 1= Disabled */
    private String enabled;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getSubject()
    {
        return subject;
    }

    public void setSubject(String subject)
    {
        this.subject = subject;
    }

    public String getGradeLevel()
    {
        return gradeLevel;
    }

    public void setGradeLevel(String gradeLevel)
    {
        this.gradeLevel = gradeLevel;
    }

    public String getSourceType()
    {
        return sourceType;
    }

    public void setSourceType(String sourceType)
    {
        this.sourceType = sourceType;
    }

    public String getSourceName()
    {
        return sourceName;
    }

    public void setSourceName(String sourceName)
    {
        this.sourceName = sourceName;
    }

    public String getSourceUrl()
    {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl)
    {
        this.sourceUrl = sourceUrl;
    }

    public String getChunkText()
    {
        return chunkText;
    }

    public void setChunkText(String chunkText)
    {
        this.chunkText = chunkText;
    }

    public Integer getChunkIndex()
    {
        return chunkIndex;
    }

    public void setChunkIndex(Integer chunkIndex)
    {
        this.chunkIndex = chunkIndex;
    }

    public String getTags()
    {
        return tags;
    }

    public void setTags(String tags)
    {
        this.tags = tags;
    }

    public String getTrustLevel()
    {
        return trustLevel;
    }

    public void setTrustLevel(String trustLevel)
    {
        this.trustLevel = trustLevel;
    }

    public String getContentHash()
    {
        return contentHash;
    }

    public void setContentHash(String contentHash)
    {
        this.contentHash = contentHash;
    }

    public String getEnabled()
    {
        return enabled;
    }

    public void setEnabled(String enabled)
    {
        this.enabled = enabled;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("title", getTitle())
                .append("subject", getSubject())
                .append("gradeLevel", getGradeLevel())
                .append("sourceType", getSourceType())
                .append("sourceName", getSourceName())
                .append("sourceUrl", getSourceUrl())
                .append("chunkIndex", getChunkIndex())
                .append("tags", getTags())
                .append("trustLevel", getTrustLevel())
                .append("contentHash", getContentHash())
                .append("enabled", getEnabled())
                .append("createTime", getCreateTime())
                .append("updateTime", getUpdateTime())
                .toString();
    }
}
