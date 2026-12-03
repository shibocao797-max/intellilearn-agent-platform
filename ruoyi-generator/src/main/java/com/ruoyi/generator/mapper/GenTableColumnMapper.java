package com.ruoyi.generator.mapper;

import java.util.List;
import com.ruoyi.generator.domain.GenTableColumn;

/**
 * Business field data layer
 * 
 * @author ruoyi
 */
public interface GenTableColumnMapper
{
    /**
     * Query column information based on table name
     * 
     * @param tableName table name
     * @return Column information
     */
    public List<GenTableColumn> selectDbTableColumnsByName(String tableName);

    /**
     * Query business field list
     * 
     * @param tableId Business field number
     * @return Business field collection
     */
    public List<GenTableColumn> selectGenTableColumnListByTableId(Long tableId);

    /**
     * Add new business fields
     * 
     * @param genTableColumn Business field information
     * @return result
     */
    public int insertGenTableColumn(GenTableColumn genTableColumn);

    /**
     * Modify business fields
     * 
     * @param genTableColumn Business field information
     * @return result
     */
    public int updateGenTableColumn(GenTableColumn genTableColumn);

    /**
     * Delete business fields
     * 
     * @param genTableColumns column data
     * @return result
     */
    public int deleteGenTableColumns(List<GenTableColumn> genTableColumns);

    /**
     * Delete business fields in batches
     * 
     * @param ids Data to be deleted ID
     * @return result
     */
    public int deleteGenTableColumnByIds(Long[] ids);
}
