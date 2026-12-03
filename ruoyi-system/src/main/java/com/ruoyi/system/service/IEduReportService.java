package com.ruoyi.system.service;

import java.util.Map;

/**
 * Study report Service Interface
 *
 * @author edu-agent
 */
public interface IEduReportService {

    /**
     * Get a learning overview — Aggregate behavior logs + Answer record + Path node + Profile
     *
     * @param userId User ID
     * @return Overview data, contains:
     * - todayMinutes: Today's study time in minutes
     * - masteredConcepts: Number of mastered concepts (From the number of profile dimensions)
     * - quizTotal: Total number of answers
     * - quizCorrectRate: Correct answer rate
     * - consecutiveDays: Consecutive study days
     * - totalStudyHours: Cumulative learning time (hours)
     * - completedNodes: Complete the number of path nodes
     * - profileDimensions: Profile dimension count
     * - dailyDuration: Near 7 days Daily study duration trend
     * - radarData: Six-dimensional capability radar chart data
     * - recentActions: Recently Behavior log list (first 10 records)
     */
    Map<String, Object> getSummary(Long userId, int rangeDays);

    /**
     * Get detailed study report
     *
     * @param userId User ID
     * @return Detailed reporting data
     */
    Map<String, Object> getDetailed(Long userId, int rangeDays);
}
