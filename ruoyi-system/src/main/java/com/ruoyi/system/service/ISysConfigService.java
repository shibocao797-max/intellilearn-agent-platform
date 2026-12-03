package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.SysConfig;

/**
 * Parameter configuration Service layer
 *
 * @author ruoyi
 */
public interface ISysConfigService
{
    /**
     * Query parameter configuration information
     *
     * @param configId Parameter configuration ID
     * @return Parameter configuration information
     */
    public SysConfig selectConfigById(Long configId);

    /**
     * Query parameter configuration information based on key name
     *
     * @param configKey Parameter key name
     * @return Parameter key value
     */
    public String selectConfigByKey(String configKey);

    /**
     * Get verification code switch
     *
     * @return true Turn on, false Close
     */
    public boolean selectCaptchaEnabled();

    /**
     * Query parameter configuration list
     *
     * @param config Parameter configuration information
     * @return Parameter configuration collection
     */
    public List<SysConfig> selectConfigList(SysConfig config);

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
     * Delete parameter information in batches
     *
     * @param configIds Parameters that need to be deleted ID
     */
    public void deleteConfigByIds(Long[] configIds);

    /**
     * Load parameter cache data
     */
    public void loadingConfigCache();

    /**
     * Clear parameter cache data
     */
    public void clearConfigCache();

    /**
     * Reset parameter cache data
     */
    public void resetConfigCache();

    /**
     * Verify whether the parameter key name is unique
     *
     * @param config Parameter information
     * @return Results
     */
    public boolean checkConfigKeyUnique(SysConfig config);
}
