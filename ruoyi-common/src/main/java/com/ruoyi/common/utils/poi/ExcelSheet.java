package com.ruoyi.common.utils.poi;

import java.util.ArrayList;
import java.util.List;

/**
 * Data information when exporting multiple Sheet
 *
 * Usage example:
 * <pre>
 *   List<ExcelSheet<?>> sheets = new ArrayList<>();
 *   sheets.add(new ExcelSheet<>(" parameter data ", configList, Config.class, " parameter information "));
 *   sheets.add(new ExcelSheet<>(" Position data ", postList, Post.class, " Position information "));
 *   return ExcelUtil.exportMultiSheet(sheets);
 * </pre>
 * 
 * @author ruoyi
 */
public class ExcelSheet<T>
{
    /** Sheet name */
    private String sheetName;

    /** Export data collection */
    private List<T> list;

    /** The entity corresponding to the data is Class */
    private Class<T> clazz;

    /** Sheet Top title (can be empty) */
    private String title;

    public ExcelSheet(String sheetName, List<T> list, Class<T> clazz)
    {
        this(sheetName, list, clazz, "");
    }

    public ExcelSheet(String sheetName, List<T> list, Class<T> clazz, String title)
    {
        this.sheetName = sheetName;
        this.list = list != null ? list : new ArrayList<>();
        this.clazz = clazz;
        this.title = title != null ? title : "";
    }

    public String getSheetName()
    {
        return sheetName;
    }

    public List<T> getList()
    {
        return list;
    }

    public Class<T> getClazz()
    {
        return clazz;
    }

    public String getTitle()
    {
        return title;
    }

    public void setSheetName(String sheetName)
    {
        this.sheetName = sheetName;
    }

    public void setList(List<T> list)
    {
        this.list = list;
    }

    public void setClazz(Class<T> clazz)
    {
        this.clazz = clazz;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }
}
