package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysOperLog;

/**
 * Operation log Data layer
 *
 * @author ruoyi
 */
public interface SysOperLogMapper
{
    /**
     * Add operation log
     *
     * @param operLog Operation log object
     */
    public void insertOperlog(SysOperLog operLog);

    /**
     * Query system operation log collection
     *
     * @param operLog Operation log object
     * @return Operation log collection
     */
    public List<SysOperLog> selectOperLogList(SysOperLog operLog);

    /**
     * Batch deletion of system operation logs
     *
     * @param operIds Operation logs that need to be deleted ID
     * @return Results
     */
    public int deleteOperLogByIds(Long[] operIds);

    /**
     * Query operation log details
     *
     * @param operId Operation ID
     * @return Operation log object
     */
    public SysOperLog selectOperLogById(Long operId);

    /**
     * Clear operation log
     */
    public void cleanOperLog();
}
