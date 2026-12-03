package com.ruoyi.generator.mapper;

import java.util.List;
import com.ruoyi.generator.domain.GenTable;

/**
 * business data layer
 * 
 * @author ruoyi
 */
public interface GenTableMapper
{
    /**
     * Query business list
     * 
     * @param genTable business information
     * @return business collection
     */
    public List<GenTable> selectGenTableList(GenTable genTable);

    /**
     * Query database list
     * 
     * @param genTable business information
     * @return Database table collection
     */
    public List<GenTable> selectDbTableList(GenTable genTable);

    /**
     * Query database list
     * 
     * @param tableNames table name group
     * @return Database table collection
     */
    public List<GenTable> selectDbTableListByNames(String[] tableNames);

    /**
     * Query all table information
     * 
     * @return table information collection
     */
    public List<GenTable> selectGenTableAll();

    /**
     * Query table ID business information
     * 
     * @param id Business ID
     * @return business information
     */
    public GenTable selectGenTableById(Long id);

    /**
     * Query table name business information
     * 
     * @param tableName table name
     * @return business information
     */
    public GenTable selectGenTableByName(String tableName);

    /**
     * New business
     * 
     * @param genTable business information
     * @return result
     */
    public int insertGenTable(GenTable genTable);

    /**
     * Modify business
     * 
     * @param genTable business information
     * @return result
     */
    public int updateGenTable(GenTable genTable);

    /**
     * Delete businesses in batches
     * 
     * @param ids Data to be deleted ID
     * @return result
     */
    public int deleteGenTableByIds(Long[] ids);

    /**
     * Create table
     *
     * @param sql table structure
     * @return result
     */
    public int createTable(String sql);
}
