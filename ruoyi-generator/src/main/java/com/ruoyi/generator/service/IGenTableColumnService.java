package com.ruoyi.generator.service;

import java.util.List;
import com.ruoyi.generator.domain.GenTableColumn;

/**
 * Business field service layer
 * 
 * @author ruoyi
 */
public interface IGenTableColumnService
{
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
     * Delete business field information
     * 
     * @param ids Data to be deleted ID
     * @return result
     */
    public int deleteGenTableColumnByIds(String ids);
}
