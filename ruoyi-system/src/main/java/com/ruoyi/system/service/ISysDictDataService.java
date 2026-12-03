package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.common.core.domain.entity.SysDictData;

/**
 * Dictionary Business layer
 *
 * @author ruoyi
 */
public interface ISysDictDataService
{
    /**
     * Query dictionary data by page based on conditions
     *
     * @param dictData Dictionary data information
     * @return Dictionary data collection information
     */
    public List<SysDictData> selectDictDataList(SysDictData dictData);

    /**
     * According to dictionary Type and dictionary key value query dictionary data information
     *
     * @param dictType Dictionary Type
     * @param dictValue Dictionary key value
     * @return Dictionary Tags
     */
    public String selectDictLabel(String dictType, String dictValue);

    /**
     * According to dictionary data ID Query information
     *
     * @param dictCode Dictionary data ID
     * @return Dictionary data
     */
    public SysDictData selectDictDataById(Long dictCode);

    /**
     * Batch delete dictionary data information
     *
     * @param dictCodes Dictionary data to be deleted ID
     */
    public void deleteDictDataByIds(Long[] dictCodes);

    /**
     * Added saved dictionary data information
     *
     * @param dictData Dictionary data information
     * @return Results
     */
    public int insertDictData(SysDictData dictData);

    /**
     * Modify the saved dictionary data information
     *
     * @param dictData Dictionary data information
     * @return Results
     */
    public int updateDictData(SysDictData dictData);
}
