package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysLogininfor;

/**
 * System access log status information Data layer
 *
 * @author ruoyi
 */
public interface SysLogininforMapper
{
    /**
     * Added system login log
     *
     * @param logininfor Access log object
     */
    public void insertLogininfor(SysLogininfor logininfor);

    /**
     * Query system login log collection
     *
     * @param logininfor Access log object
     * @return Login record collection
     */
    public List<SysLogininfor> selectLogininforList(SysLogininfor logininfor);

    /**
     * Delete system login logs in batches
     *
     * @param infoIds Login logs that need to be deleted ID
     * @return Results
     */
    public int deleteLogininforByIds(Long[] infoIds);

    /**
     * Clear system login log
     *
     * @return Results
     */
    public int cleanLogininfor();
}
