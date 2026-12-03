package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.SysNotice;

/**
 * Announcement read record Service layer
 *
 * @author ruoyi
 */
public interface ISysNoticeReadService
{
    /**
     * Mark as read (Idempotent, No error will be reported if called repeatedly)
     *
     * @param noticeId Announcement ID
     * @param userId User ID
     */
    public void markRead(Long noticeId, Long userId);

    /**
     * Query unread announcement count for a user
     *
     * @param userId User ID
     * @return Unread count
     */
    public int selectUnreadCount(Long userId);

    /**
     * Query the announcement list and mark the current users read status (Used for home page display)
     *
     * @param userId User ID
     * @param limit most Number of results
     * @return with isRead List of tagged announcements
     */
    public List<SysNotice> selectNoticeListWithReadStatus(Long userId, int limit);

    /**
     * Batch mark as read
     *
     * @param userId User ID
     * @param noticeIds Announcement ID array
     */
    public void markReadBatch(Long userId, Long[] noticeIds);

    /**
     * Hide only one announcement from the current user.
     *
     * @param noticeId Announcement ID
     * @param userId User ID
     * @return Whether hidden successfully
     */
    public boolean hideNoticeForUser(Long noticeId, Long userId);

    /**
     * Query has been reading User list of a certain announcement
     *
     * @param noticeId Announcement ID
     * @param searchValue Search value
     * @return Read user list
     */
    public List<Map<String, Object>> selectReadUsersByNoticeId(Long noticeId, String searchValue);

    /**
     * Clear corresponding read records when deleting announcements
     *
     * @param noticeIds Announcement ID array
     */
    public void deleteByNoticeIds(Long[] noticeIds);
}
