package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysNotice;

/**
 * Announcement table Data layer
 *
 * @author ruoyi
 */
public interface SysNoticeMapper
{
    /**
     * Query announcement information
     *
     * @param noticeId Announcement ID
     * @return Announcement information
     */
    public SysNotice selectNoticeById(Long noticeId);

    /**
     * Query announcement list
     *
     * @param notice Announcement information
     * @return Announcement collection
     */
    public List<SysNotice> selectNoticeList(SysNotice notice);

    /**
     * New announcement
     *
     * @param notice Announcement information
     * @return Results
     */
    public int insertNotice(SysNotice notice);

    /**
     * Modification announcement
     *
     * @param notice Announcement information
     * @return Results
     */
    public int updateNotice(SysNotice notice);

    /**
     * Batch deletion announcements
     *
     * @param noticeId Announcement ID
     * @return Results
     */
    public int deleteNoticeById(Long noticeId);

    /**
     * Batch deletion of announcement information
     *
     * @param noticeIds Announcements that need to be deleted ID
     * @return Results
     */
    public int deleteNoticeByIds(Long[] noticeIds);
}
