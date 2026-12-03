package com.ruoyi.quartz.mapper;

import java.util.List;
import com.ruoyi.quartz.domain.SysJob;

/**
 * Scheduling task information data layer
 * 
 * @author ruoyi
 */
public interface SysJobMapper
{
    /**
     * Query the scheduling task log collection
     * 
     * @param job Scheduling information
     * @return Operation log collection
     */
    public List<SysJob> selectJobList(SysJob job);

    /**
     * Query all scheduled tasks
     * 
     * @return Scheduling task list
     */
    public List<SysJob> selectJobAll();

    /**
     * Query scheduling task information through scheduling ID
     * 
     * @param jobId Scheduling ID
     * @return Role object information
     */
    public SysJob selectJobById(Long jobId);

    /**
     * Delete scheduling task information through scheduling ID
     * 
     * @param jobId Scheduling ID
     * @return result
     */
    public int deleteJobById(Long jobId);

    /**
     * Delete scheduled task information in batches
     * 
     * @param ids Data to be deleted ID
     * @return result
     */
    public int deleteJobByIds(Long[] ids);

    /**
     * Modify scheduled task information
     * 
     * @param job Scheduling task information
     * @return result
     */
    public int updateJob(SysJob job);

    /**
     * Add scheduling task information
     * 
     * @param job Scheduling task information
     * @return result
     */
    public int insertJob(SysJob job);
}
