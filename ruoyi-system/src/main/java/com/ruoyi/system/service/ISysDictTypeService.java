package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;

/**
 * Dictionary Business layer
 *
 * @author ruoyi
 */
public interface ISysDictTypeService
{
    /**
     * Paging dictionary query based on conditions Type
     *
     * @param dictType Dictionary Type Information
     * @return Dictionary Type Collection information
     */
    public List<SysDictType> selectDictTypeList(SysDictType dictType);

    /**
     * According to all dictionaries Type
     *
     * @return Dictionary Type Collection information
     */
    public List<SysDictType> selectDictTypeAll();

    /**
     * According to dictionary Type Query dictionary data
     *
     * @param dictType Dictionary Type
     * @return Dictionary data collection information
     */
    public List<SysDictData> selectDictDataByType(String dictType);

    /**
     * According to dictionary TypeID Query information
     *
     * @param dictId Dictionary TypeID
     * @return Dictionary Type
     */
    public SysDictType selectDictTypeById(Long dictId);

    /**
     * According to dictionary Type Query information
     *
     * @param dictType Dictionary Type
     * @return Dictionary Type
     */
    public SysDictType selectDictTypeByType(String dictType);

    /**
     * Batch delete dictionary information
     *
     * @param dictIds Dictionary to be deleted ID
     */
    public void deleteDictTypeByIds(Long[] dictIds);

    /**
     * Load dictionary cache data
     */
    public void loadingDictCache();

    /**
     * Clear dictionary cache data
     */
    public void clearDictCache();

    /**
     * Reset dictionary cache data
     */
    public void resetDictCache();

    /**
     * Added new saved dictionary Type Information
     *
     * @param dictType Dictionary Type Information
     * @return Results
     */
    public int insertDictType(SysDictType dictType);

    /**
     * Modify the saved dictionary Type Information
     *
     * @param dictType Dictionary Type Information
     * @return Results
     */
    public int updateDictType(SysDictType dictType);

    /**
     * Check dictionary Type Is it unique?
     *
     * @param dictType Dictionary Type
     * @return Results
     */
    public boolean checkDictTypeUnique(SysDictType dictType);
}
