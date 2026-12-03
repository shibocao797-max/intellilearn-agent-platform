package com.ruoyi.system.ai.tool;

import com.ruoyi.system.domain.LearningBehaviorLog;
import com.ruoyi.system.mapper.LearningBehaviorLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Behavior log tool for recording and aggregating learning activity.
 *
 * Persists to learning_behavior_log and aggregates statistics.
 * Provides data for learning reports, the user dashboard, and outcome evaluation.
 *
 * @author edu-agent
 */
@Component
public class BehaviorTool {

    private static final Logger log = LoggerFactory.getLogger(BehaviorTool.class);

    @Autowired
    private LearningBehaviorLogMapper behaviorLogMapper;

    /** Maximum dates queried for Java-side streak calculation */
    private static final int MAX_CONSECUTIVE_DAYS_QUERY = 60;

    /**
     * Record learning activity in learning_behavior_log.
     *
     * @param userId       User ID
     * @param actionType   Action type（VIEW_RESOURCE / ANSWER_QUIZ / COMPLETE_NODE / CONVERSATION / START_QUIZ / GENERATE_RESOURCE）
     * @param targetType   Target type（resource / quiz / path_node / agent）
     * @param targetId     Target ID (nullable)
     * @param durationSec  Duration in seconds (may be 0)
     */
    public void logBehavior(Long userId, String actionType, String targetType,
                            Long targetId, int durationSec) {
        try {
            LearningBehaviorLog logEntry = new LearningBehaviorLog(
                    userId, actionType, targetType, targetId, null);
            logEntry.setDurationSec(durationSec > 0 ? durationSec : null);
            logEntry.setCreateTime(new Date());
            behaviorLogMapper.insertLog(logEntry);
            log.debug("Behavior record: userId={}, action={}, target={}, targetId={}",
                    userId, actionType, targetType, targetId);
        } catch (Exception e) {
            // A logging failure does not block the main workflow.
            log.warn("Behavior log write failed (main workflow is unaffected): userId={}, action={}, error={}",
                    userId, actionType, e.getMessage());
        }
    }

    /**
     * Record learning activity with sessionId.
     *
     * @param userId       User ID
     * @param actionType   Action type
     * @param targetType   Target type
     * @param targetId     Objective ID
     * @param sessionId    Session ID
     * @param durationSec  Duration in seconds
     */
    public void logBehavior(Long userId, String actionType, String targetType,
                            Long targetId, String sessionId, int durationSec) {
        try {
            LearningBehaviorLog logEntry = new LearningBehaviorLog(
                    userId, actionType, targetType, targetId, sessionId);
            logEntry.setDurationSec(durationSec > 0 ? durationSec : null);
            logEntry.setCreateTime(new Date());
            behaviorLogMapper.insertLog(logEntry);
            log.debug("Behavior record: userId={}, action={}, target={}, sessionId={}",
                    userId, actionType, targetType, sessionId);
        } catch (Exception e) {
            log.warn("Behavior log write failed (main workflow is unaffected): userId={}, action={}, error={}",
                    userId, actionType, e.getMessage());
        }
    }

    /**
     * Get aggregate learning activity for the user's last N days.
     *
     * @param userId User ID
     * @param days   Number of days (1=today, 7=past week, 30=past month)
     * @return Statistical summary, including：
     *   - totalStudyHours: Total study time in hours
     *   - completedNodes:  Completed nodes
     *   - quizCorrectRate: Answer accuracy (0-100%)
     *   - consecutiveDays: Consecutive study days
     *   - todayMinutes:    Today's study time in minutes
     *   - totalActions:    Total actions
     *   - actionDistribution: Action type distribution
     *   - dailyDuration:   Daily study duration trend
     */
    public Map<String, Object> getRecentStats(Long userId, int days) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalStudyHours", 0.0);
        result.put("completedNodes", 0);
        result.put("quizCorrectRate", "0%");
        result.put("consecutiveDays", 0);
        result.put("todayMinutes", 0);
        result.put("totalActions", 0);
        result.put("actionDistribution", List.of());
        result.put("dailyDuration", List.of());
        result.put("sourceAvailable", false);

        try {
            // ① Aggregate statistics within the specified period
            Map<String, Object> stats = behaviorLogMapper.selectStatsByDays(userId, days);
            if (stats != null) {
                long totalDurationSec = stats.get("totalDurationSec") != null
                        ? ((Number) stats.get("totalDurationSec")).longValue() : 0L;
                long totalCount = stats.get("totalCount") != null
                        ? ((Number) stats.get("totalCount")).longValue() : 0L;
                long completeNodeCount = stats.get("completeNodeCount") != null
                        ? ((Number) stats.get("completeNodeCount")).longValue() : 0L;
                result.put("totalStudyHours", Math.round(totalDurationSec / 3600.0 * 10.0) / 10.0);
                result.put("completedNodes", (int) completeNodeCount);
                result.put("totalActions", (int) totalCount);
            }

            // ② Today's study duration, in minutes
            Map<String, Object> todayStats = behaviorLogMapper.selectStatsByDays(userId, 1);
            if (todayStats != null && todayStats.get("totalDurationSec") != null) {
                long todaySec = ((Number) todayStats.get("totalDurationSec")).longValue();
                int todayMinutes = (int) Math.round(todaySec / 60.0);
                result.put("todayMinutes", todayMinutes);
            }

            // ③ Action type distribution
            List<Map<String, Object>> dist = behaviorLogMapper.selectActionDistribution(userId, days);
            if (dist != null) result.put("actionDistribution", dist);

            // ④ Daily study duration trend
            List<Map<String, Object>> daily = behaviorLogMapper.selectDailyDuration(userId, days);
            if (daily != null) result.put("dailyDuration", daily);

            // ⑤ Study streak (computed in Java from active dates to avoid complex SQL)
            int consecutiveDays = computeConsecutiveDays(userId);
            result.put("consecutiveDays", consecutiveDays);
            result.put("sourceAvailable", true);

        } catch (Exception e) {
            log.warn("Behavior aggregation failed (returning an empty result): userId={}, error={}", userId, e.getMessage());
        }

        log.debug("Behavior statistics query: userId={}, days={}, result={}", userId, days, result);
        return result;
    }

    /**
     * Compute the study streak in Java, counting backward from today until an inactive day.
     *
     * Algorithm: load active dates from the last 60 days as a Set<LocalDate>,
     * then count backward from today, stopping at the first missing date.
     */
    private int computeConsecutiveDays(Long userId) {
        List<String> dateStrs = behaviorLogMapper.selectConsecutiveDays(userId);
        if (dateStrs == null || dateStrs.isEmpty()) return 0;

        Set<LocalDate> activeDates = new HashSet<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (String ds : dateStrs) {
            try {
                activeDates.add(LocalDate.parse(ds, fmt));
            } catch (Exception ignore) {
                // Skip dates that fail to parse.
            }
        }

        int consecutive = 0;
        LocalDate cursor = LocalDate.now();
        // Count backward from today, up to 60 days.
        for (int i = 0; i < MAX_CONSECUTIVE_DAYS_QUERY; i++) {
            if (activeDates.contains(cursor)) {
                consecutive++;
                cursor = cursor.minus(1, ChronoUnit.DAYS);
            } else {
                break;  // Stop counting.
            }
        }
        return consecutive;
    }

    /**
     * Get the user's latest N behavior logs.
     *
     * @param userId User ID
     * @param limit  Number of results
     * @return Behavior log list
     */
    public List<LearningBehaviorLog> getRecentLogs(Long userId, int limit) {
        try {
            return behaviorLogMapper.selectRecentByUser(userId, limit);
        } catch (Exception e) {
            log.warn("Behavior log query failed: userId={}, error={}", userId, e.getMessage());
            return List.of();
        }
    }

    /** Load recent activity within the selected reporting period so the activity list matches the range. */
    public List<LearningBehaviorLog> getRecentLogs(Long userId, int days, int limit) {
        return behaviorLogMapper.selectRecentByUserAndDays(userId, days, limit);
    }

}
