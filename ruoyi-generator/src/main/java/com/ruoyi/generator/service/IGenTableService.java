package com.ruoyi.generator.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.generator.domain.GenTable;

/**
 * business service layer
 * 
 * @author ruoyi
 */
public interface IGenTableService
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
     * Query business information
     * 
     * @param id Business ID
     * @return business information
     */
    public GenTable selectGenTableById(Long id);

    /**
     * Modify business
     * 
     * @param genTable business information
     * @return result
     */
    public void updateGenTable(GenTable genTable);

    /**
     * Delete business information
     * 
     * @param tableIds Table data to be deleted ID
     * @return result
     */
    public void deleteGenTableByIds(Long[] tableIds);

    /**
     * Create table
     *
     * @param sql Create table statement
     * @return result
     */
    public boolean createTable(String sql);

    /**
     * Import table structure
     *
     * @param tableList Import table list
     * @param tplWebType Frontend type
     * @param operName operator
     */
    public void importGenTable(List<GenTable> tableList, String tplWebType, String operName);

    /**
     * Preview code
     * 
     * @param tableId table number
     * @return Preview data list
     */
    public Map<String, String> previewCode(Long tableId);

    /**
     * Generate code (download method)
     * 
     * @param tableName table name
     * @return data
     */
    public byte[] downloadCode(String tableName);

    /**
     * Generate code (custom path)
     * 
     * @param tableName table name
     * @return data
     */
    public void generatorCode(String tableName);

    /**
     * Sync database
     * 
     * @param tableName table name
     */
    public void synchDb(String tableName);

    /**
     * Generate codes in batches (download method)
     * 
     * @param tableNames table array
     * @return data
     */
    public byte[] downloadCode(String[] tableNames);

    /**
     * Modify and save parameter verification
     * 
     * @param genTable business information
     */
    public void validateEdit(GenTable genTable);
}
