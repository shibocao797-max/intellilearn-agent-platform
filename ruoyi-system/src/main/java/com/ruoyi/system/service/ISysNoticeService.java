package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.SysNotice;

/**
 * Announcement Service layer
 *
 * @author ruoyi
 */
public interface ISysNoticeService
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
     * Delete announcement information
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
