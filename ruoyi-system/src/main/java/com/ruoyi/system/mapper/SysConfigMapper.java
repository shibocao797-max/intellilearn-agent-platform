package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysConfig;

/**
 * Parameter configuration Data layer
 *
 * @author ruoyi
 */
public interface SysConfigMapper
{
    /**
     * Query parameter configuration information
     *
     * @param config Parameter configuration information
     * @return Parameter configuration information
     */
    public SysConfig selectConfig(SysConfig config);

    /**
     * through ID Query configuration
     *
     * @param configId Parameters ID
     * @return Parameter configuration information
     */
    public SysConfig selectConfigById(Long configId);

    /**
     * Query parameter configuration list
     *
     * @param config Parameter configuration information
     * @return Parameter configuration collection
     */
    public List<SysConfig> selectConfigList(SysConfig config);

    /**
     * Query parameter configuration information based on key name
     *
     * @param configKey Parameter key name
     * @return Parameter configuration information
     */
    public SysConfig checkConfigKeyUnique(String configKey);

    /**
     * New parameter configuration
     *
     * @param config Parameter configuration information
     * @return Results
     */
    public int insertConfig(SysConfig config);

    /**
     * Modify parameter configuration
     *
     * @param config Parameter configuration information
     * @return Results
     */
    public int updateConfig(SysConfig config);

    /**
     * Delete parameter configuration
     *
     * @param configId Parameters ID
     * @return Results
     */
    public int deleteConfigById(Long configId);

    /**
     * Delete parameter information in batches
     *
     * @param configIds Parameters that need to be deleted ID
     * @return Results
     */
    public int deleteConfigByIds(Long[] configIds);
}
