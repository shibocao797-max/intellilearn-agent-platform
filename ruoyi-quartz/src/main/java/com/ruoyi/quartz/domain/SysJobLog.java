package com.ruoyi.quartz.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Scheduled task scheduling log table sys_job_log
 * 
 * @author ruoyi
 */
public class SysJobLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    @Excel(importNames = {"\u65e5\u5fd7\u5e8f\u53f7"}, name = "Log ID")
    private Long jobLogId;

    /** Task name */
    @Excel(importNames = {"\u4efb\u52a1\u540d\u79f0"}, name = "Task name")
    private String jobName;

    /** Task group name */
    @Excel(importNames = {"\u4efb\u52a1\u7ec4\u540d"}, name = "Task group")
    private String jobGroup;

    /** call target string */
    @Excel(importNames = {"\u8c03\u7528\u76ee\u6807\u5b57\u7b26\u4e32"}, name = "Invocation target")
    private String invokeTarget;

    /** Log information */
    @Excel(importNames = {"\u65e5\u5fd7\u4fe1\u606f"}, name = "Log message")
    private String jobMessage;

    /** Execution status (0 normal, 1 failed) */
    @Excel(importNames = {"\u6267\u884c\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u5931\u8d25", name = "Execution status", readConverterExp = "0=Success,1=Failure")
    private String status;

    /** Exception information */
    @Excel(importNames = {"\u5f02\u5e38\u4fe1\u606f"}, name = "Exception details")
    private String exceptionInfo;

    /** start time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    /** end time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    public Long getJobLogId()
    {
        return jobLogId;
    }

    public void setJobLogId(Long jobLogId)
    {
        this.jobLogId = jobLogId;
    }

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

    public String getInvokeTarget()
    {
        return invokeTarget;
    }

    public void setInvokeTarget(String invokeTarget)
    {
        this.invokeTarget = invokeTarget;
    }

    public String getJobMessage()
    {
        return jobMessage;
    }

    public void setJobMessage(String jobMessage)
    {
        this.jobMessage = jobMessage;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getExceptionInfo()
    {
        return exceptionInfo;
    }

    public void setExceptionInfo(String exceptionInfo)
    {
        this.exceptionInfo = exceptionInfo;
    }

    public Date getStartTime()
    {
        return startTime;
    }

    public void setStartTime(Date startTime)
    {
        this.startTime = startTime;
    }
    
    public Date getEndTime()
    {
        return endTime;
    }

    public void setEndTime(Date endTime)
    {
        this.endTime = endTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("jobLogId", getJobLogId())
            .append("jobName", getJobName())
            .append("jobGroup", getJobGroup())
            .append("jobMessage", getJobMessage())
            .append("status", getStatus())
            .append("exceptionInfo", getExceptionInfo())
            .append("startTime", getStartTime())
            .append("stopTime", getEndTime())
            .toString();
    }
}
