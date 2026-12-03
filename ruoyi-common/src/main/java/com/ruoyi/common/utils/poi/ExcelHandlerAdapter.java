package com.ruoyi.common.utils.poi;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * Excel data format processing adapter
 * 
 * @author ruoyi
 */
public interface ExcelHandlerAdapter
{
    /**
     * Format
     * 
     * @param value cell data value
     * @param args excel annotation args parameter group
     * @param cell cell object
     * @param wb workbook object
     *
     * @return processed value
     */
    Object format(Object value, String[] args, Cell cell, Workbook wb);
}
