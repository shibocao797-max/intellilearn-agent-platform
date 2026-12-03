package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.common.core.domain.entity.SysDictType;

/**
 * Dictionary table Data layer
 *
 * @author ruoyi
 */
public interface SysDictTypeMapper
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
     * via dictionary ID Delete dictionary information
     *
     * @param dictId Dictionary ID
     * @return Results
     */
    public int deleteDictTypeById(Long dictId);

    /**
     * Delete dictionaries in batches Type Information
     *
     * @param dictIds Dictionary to be deleted ID
     * @return Results
     */
    public int deleteDictTypeByIds(Long[] dictIds);

    /**
     * Add new dictionary Type Information
     *
     * @param dictType Dictionary Type Information
     * @return Results
     */
    public int insertDictType(SysDictType dictType);

    /**
     * Modify dictionary Type Information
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
    public SysDictType checkDictTypeUnique(String dictType);
}
