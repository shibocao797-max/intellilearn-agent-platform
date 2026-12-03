package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.LearningBehaviorLog;

/**
 * Data access for learning activity records.
 *
 * @author edu-agent
 */
public interface LearningBehaviorLogMapper {

    /** Insert a learning activity record. */
    int insertLog(LearningBehaviorLog log);

    /**
     * Load the user's most recent activity records.
     *
     * @param userId User ID
     * @param limit Maximum number of results
     */
    List<LearningBehaviorLog> selectRecentByUser(Long userId, int limit);

    /** Query the recent behavior within the specified statistical range. */
    List<LearningBehaviorLog> selectRecentByUserAndDays(Long userId, int days, int limit);

    /**
     * Aggregate user activity statistics within the specified number of days.
     *
     * @param userId User ID
     * @param days Number of recent days, including today
     * @return Aggregated statistics including totalCount and uniqueDates
     */
    Map<String, Object> selectStatsByDays(Long userId, int days);

    /**
     * Count each activity type within the user's recent reporting period.
     *
     * @param userId User ID
     * @param days Recent days
     * @return Counts by activity type, such as [{actionType:"VIEW_RESOURCE", cnt:15},...]
     */
    List<Map<String, Object>> selectActionDistribution(Long userId, int days);

    /**
     * Aggregate the user's daily study duration over the recent reporting period.
     *
     * @param userId User ID
     * @param days Recent days
     * @return Daily study minutes, such as [{date:"2026-06-05", minutes:85},...]
     */
    List<Map<String, Object>> selectDailyDuration(Long userId, int days);

    /**
     * Load recent active dates as strings such as "2026-06-06".
     * The service counts consecutive study days backward from today until the first gap.
     *
     * @param userId User ID
     * @return Unique active dates in descending order
     */
    List<String> selectConsecutiveDays(Long userId);
}
