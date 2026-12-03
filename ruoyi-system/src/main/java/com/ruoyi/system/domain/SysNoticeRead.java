package com.ruoyi.system.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * Announcement read-receipt table sys_notice_read
 *
 * @author ruoyi
 */
public class SysNoticeRead
{
    /** Primary key */
    private Long readId;

    /** Announcement ID */
    private Long noticeId;

    /** User ID */
    private Long userId;

    /** reading time */
    private Date readTime;

    /** Current user hiding time */
    private Date deletedTime;

    public Long getReadId()
    {
        return readId;
    }

    public void setReadId(Long readId)
    {
        this.readId = readId;
    }

    public Long getNoticeId()
    {
        return noticeId;
    }

    public void setNoticeId(Long noticeId)
    {
        this.noticeId = noticeId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Date getReadTime()
    {
        return readTime;
    }

    public void setReadTime(Date readTime)
    {
        this.readTime = readTime;
    }

    public Date getDeletedTime()
    {
        return deletedTime;
    }

    public void setDeletedTime(Date deletedTime)
    {
        this.deletedTime = deletedTime;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("readId", getReadId())
            .append("noticeId", getNoticeId())
            .append("userId", getUserId())
            .append("readTime", getReadTime())
            .append("deletedTime", getDeletedTime())
            .toString();
    }
}
