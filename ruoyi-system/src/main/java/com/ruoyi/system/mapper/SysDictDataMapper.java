package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.common.core.domain.entity.SysDictData;

/**
 * Dictionary table Data layer
 *
 * @author ruoyi
 */
public interface SysDictDataMapper
{
    /**
     * Query dictionary data by page based on conditions
     *
     * @param dictData Dictionary data information
     * @return Dictionary data collection information
     */
    public List<SysDictData> selectDictDataList(SysDictData dictData);

    /**
     * According to dictionary Type Query dictionary data
     *
     * @param dictType Dictionary Type
     * @return Dictionary data collection information
     */
    public List<SysDictData> selectDictDataByType(String dictType);

    /**
     * According to dictionary Type and dictionary key value query dictionary data information
     *
     * @param dictType Dictionary Type
     * @param dictValue Dictionary key value
     * @return Dictionary Tags
     */
    public String selectDictLabel(@Param("dictType") String dictType, @Param("dictValue") String dictValue);

    /**
     * According to dictionary data ID Query information
     *
     * @param dictCode Dictionary data ID
     * @return Dictionary data
     */
    public SysDictData selectDictDataById(Long dictCode);

    /**
     * Query dictionary data
     *
     * @param dictType Dictionary Type
     * @return Dictionary data
     */
    public int countDictDataByType(String dictType);

    /**
     * via dictionary ID Delete dictionary data information
     *
     * @param dictCode Dictionary data ID
     * @return Results
     */
    public int deleteDictDataById(Long dictCode);

    /**
     * Batch delete dictionary data information
     *
     * @param dictCodes Dictionary data to be deleted ID
     * @return Results
     */
    public int deleteDictDataByIds(Long[] dictCodes);

    /**
     * Added dictionary data information
     *
     * @param dictData Dictionary data information
     * @return Results
     */
    public int insertDictData(SysDictData dictData);

    /**
     * Modify dictionary data information
     *
     * @param dictData Dictionary data information
     * @return Results
     */
    public int updateDictData(SysDictData dictData);

    /**
     * Modify dictionary synchronously Type
     *
     * @param oldDictType Old dictionary Type
     * @param newDictType Old and new dictionaries Type
     * @return Results
     */
    public int updateDictDataType(@Param("oldDictType") String oldDictType, @Param("newDictType") String newDictType);
}
