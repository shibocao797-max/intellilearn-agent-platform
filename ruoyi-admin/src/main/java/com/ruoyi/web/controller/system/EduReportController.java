package com.ruoyi.web.controller.system;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.IEduReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Learning Report Controller - Aggregate multiple data sources to generate real learning reports
 *
 * @author edu-agent
 */
@RestController
@RequestMapping("/edu/report")
public class EduReportController extends BaseController {

    @Autowired
    private IEduReportService eduReportService;

    /**
     * Learning Overview - For use by the statistics card + chart on the user homepage
     *
     * GET /edu/report/summary
     * Return : todayMinutes, masteredConcepts, quizTotal, quizCorrectRate,
     *       consecutiveDays, totalStudyHours, completedNodes, radarData, dailyDuration
     */
    @GetMapping("/summary")
    public AjaxResult getSummary(@RequestParam(defaultValue = "30") Integer rangeDays) {
        Long userId = SecurityUtils.getUserId();
        Map<String, Object> summary = eduReportService.getSummary(userId, rangeDays == null ? 30 : rangeDays);
        return success(summary);
    }

    /**
     * Detailed reports - including behavior logs, answer records, learning paths and other information
     *
     * GET /edu/report/detailed
     */
    @GetMapping("/detailed")
    public AjaxResult getDetailed(@RequestParam(defaultValue = "30") Integer rangeDays) {
        Long userId = SecurityUtils.getUserId();
        Map<String, Object> detailed = eduReportService.getDetailed(userId, rangeDays == null ? 30 : rangeDays);
        return success(detailed);
    }
}
