package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.SysNotice;
import com.ruoyi.system.domain.SysNoticeRead;

/**
 * Data access for announcement read records.
 *
 * @author ruoyi
 */
public interface SysNoticeReadMapper
{
    /**
     * Add read record (Ignore duplicates)
     *
     * @param noticeRead Read records
     * @return Results
     */
    public int insertNoticeRead(SysNoticeRead noticeRead);

    /**
     * Query unread announcement count for a user
     *
     * @param userId User ID
     * @return Unread count
     */
    public int selectUnreadCount(@Param("userId") Long userId);

    /**
     * Query whether a user has read an announcement
     *
     * @param noticeId Announcement ID
     * @param userId User ID
     * @return Number of records read (0 Unread 1 Read)
     */
    public int selectIsRead(@Param("noticeId") Long noticeId, @Param("userId") Long userId);

    /**
     * Batch mark as read
     *
     * @param userId User ID
     * @param noticeIds Announcement ID array
     * @return Results
     */
    public int insertNoticeReadBatch(@Param("userId") Long userId, @Param("noticeIds") Long[] noticeIds);

    /**
     * Hide a normal announcement for the current user without affecting its content or other users.
     *
     * @param noticeId Announcement ID
     * @param userId User ID
     * @return Number of affected rows
     */
    public int hideNoticeForUser(@Param("noticeId") Long noticeId, @Param("userId") Long userId);

    /**
     * Load announcements and read status in one query with a SQL result limit.
     *
     * @param userId User ID
     * @param limit Maximum number of results
     * @return Announcements with their isRead status
     */
    public List<SysNotice> selectNoticeListWithReadStatus(@Param("userId") Long userId, @Param("limit") int limit);

    /**
     * List the users who have read an announcement.
     *
     * @param noticeId Announcement ID
     * @param searchValue Search value
     * @return Users who have read the announcement
     */
    public List<Map<String, Object>> selectReadUsersByNoticeId(@Param("noticeId") Long noticeId, @Param("searchValue") String searchValue);

    /**
     * Clear corresponding read records when deleting announcements
     *
     * @param noticeIds Announcement ID array
     * @return Results
     */
    public int deleteByNoticeIds(@Param("noticeIds") Long[] noticeIds);
}
