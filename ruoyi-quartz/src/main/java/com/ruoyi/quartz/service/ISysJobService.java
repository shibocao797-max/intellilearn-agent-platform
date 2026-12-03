package com.ruoyi.quartz.service;

import java.util.List;
import org.quartz.SchedulerException;
import com.ruoyi.common.exception.job.TaskException;
import com.ruoyi.quartz.domain.SysJob;

/**
 * Scheduled task scheduling information service layer
 * 
 * @author ruoyi
 */
public interface ISysJobService
{
    /**
     * Get the scheduled tasks of the quartz scheduler
     * 
     * @param job Scheduling information
     * @return Scheduling task collection
     */
    public List<SysJob> selectJobList(SysJob job);

    /**
     * Query scheduling information through scheduling task ID
     * 
     * @param jobId Scheduling task ID
     * @return Scheduling task object information
     */
    public SysJob selectJobById(Long jobId);

    /**
     * Pause task
     * 
     * @param job Scheduling information
     * @return result
     */
    public int pauseJob(SysJob job) throws SchedulerException;

    /**
     * recovery task
     * 
     * @param job Scheduling information
     * @return result
     */
    public int resumeJob(SysJob job) throws SchedulerException;

    /**
     * After deleting the task, the corresponding trigger will also be deleted.
     * 
     * @param job Scheduling information
     * @return result
     */
    public int deleteJob(SysJob job) throws SchedulerException;

    /**
     * Delete scheduling information in batches
     * 
     * @param jobIds Task ID that needs to be deleted
     * @return result
     */
    public void deleteJobByIds(Long[] jobIds) throws SchedulerException;

    /**
     * Task scheduling status modification
     * 
     * @param job Scheduling information
     * @return result
     */
    public int changeStatus(SysJob job) throws SchedulerException;

    /**
     * Run task now
     * 
     * @param job Scheduling information
     * @return result
     */
    public boolean run(SysJob job) throws SchedulerException;

    /**
     * Add new task
     * 
     * @param job Scheduling information
     * @return result
     */
    public int insertJob(SysJob job) throws SchedulerException, TaskException;

    /**
     * update task
     * 
     * @param job Scheduling information
     * @return result
     */
    public int updateJob(SysJob job) throws SchedulerException, TaskException;

    /**
     * Verify whether the cron expression is valid
     * 
     * @param cronExpression expression
     * @return result
     */
    public boolean checkCronExpressionIsValid(String cronExpression);
}
