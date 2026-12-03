package com.ruoyi.quartz.domain;

import java.util.Date;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.constant.ScheduleConstants;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.quartz.util.CronUtils;

/**
 * Scheduled task schedule sys_job
 * 
 * @author ruoyi
 */
public class SysJob extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Task ID */
    @Excel(importNames = {"\u4efb\u52a1\u5e8f\u53f7"}, name = "Task ID", cellType = ColumnType.NUMERIC)
    private Long jobId;

    /** Task name */
    @Excel(importNames = {"\u4efb\u52a1\u540d\u79f0"}, name = "Task name")
    private String jobName;

    /** Task group name */
    @Excel(importNames = {"\u4efb\u52a1\u7ec4\u540d"}, name = "Task group")
    private String jobGroup;

    /** call target string */
    @Excel(importNames = {"\u8c03\u7528\u76ee\u6807\u5b57\u7b26\u4e32"}, name = "Invocation target")
    private String invokeTarget;

    /** cron execution expression */
    @Excel(importNames = {"\u6267\u884c\u8868\u8fbe\u5f0f "}, name = "Cron expression")
    private String cronExpression;

    /** cron plan strategy */
    @Excel(importNames = {"\u8ba1\u5212\u7b56\u7565 "}, importConverterExp = "0=\u9ed8\u8ba4,1=\u7acb\u5373\u89e6\u53d1\u6267\u884c,2=\u89e6\u53d1\u4e00\u6b21\u6267\u884c,3=\u4e0d\u89e6\u53d1\u7acb\u5373\u6267\u884c", name = "Misfire policy", readConverterExp = "0=Default,1=Fire immediately,2=Fire once,3=Do not fire immediately")
    private String misfirePolicy = ScheduleConstants.MISFIRE_DEFAULT;

    /** Whether to execute concurrently (0 allows, 1 prohibits) */
    @Excel(importNames = {"\u5e76\u53d1\u6267\u884c"}, importConverterExp = "0=\u5141\u8bb8,1=\u7981\u6b62", name = "Concurrent execution", readConverterExp = "0=Allowed,1=Prohibited")
    private String concurrent;

    /** Task status (0 normal, 1 suspended) */
    @Excel(importNames = {"\u4efb\u52a1\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u6682\u505c", name = "Task status", readConverterExp = "0=Active,1=Paused")
    private String status;

    public Long getJobId()
    {
        return jobId;
    }

    public void setJobId(Long jobId)
    {
        this.jobId = jobId;
    }

    @NotBlank(message = "Task name is required")
    @Size(min = 0, max = 64, message = "Task name must not exceed 64 characters")
    public String getJobName()
    {
        return jobName;
    }

    public void setJobName(String jobName)
    {
        this.jobName = jobName;
    }

    public String getJobGroup()
    {
        return jobGroup;
    }

    public void setJobGroup(String jobGroup)
    {
        this.jobGroup = jobGroup;
    }

    @NotBlank(message = "Invocation target is required")
    @Size(min = 0, max = 500, message = "Invocation target must not exceed 500 characters")
    public String getInvokeTarget()
    {
        return invokeTarget;
    }

    public void setInvokeTarget(String invokeTarget)
    {
        this.invokeTarget = invokeTarget;
    }

    @NotBlank(message = "Cron expression is required")
    @Size(min = 0, max = 255, message = "Cron expression must not exceed 255 characters")
    public String getCronExpression()
    {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression)
    {
        this.cronExpression = cronExpression;
    }

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    public Date getNextValidTime()
    {
        if (StringUtils.isNotEmpty(cronExpression))
        {
            return CronUtils.getNextExecution(cronExpression);
        }
        return null;
    }

    public String getMisfirePolicy()
    {
        return misfirePolicy;
    }

    public void setMisfirePolicy(String misfirePolicy)
    {
        this.misfirePolicy = misfirePolicy;
    }

    public String getConcurrent()
    {
        return concurrent;
    }

    public void setConcurrent(String concurrent)
    {
        this.concurrent = concurrent;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("jobId", getJobId())
            .append("jobName", getJobName())
            .append("jobGroup", getJobGroup())
            .append("cronExpression", getCronExpression())
            .append("nextValidTime", getNextValidTime())
            .append("misfirePolicy", getMisfirePolicy())
            .append("concurrent", getConcurrent())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
