package com.ruoyi.common.core.page;

import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.utils.ServletUtils;

/**
 * Table data processing
 * 
 * @author ruoyi
 */
public class TableSupport
{
    /**
     * Current record starting index
     */
    public static final String PAGE_NUM = "pageNum";

    /**
     * Display number of records per page
     */
    public static final String PAGE_SIZE = "pageSize";

    /**
     * sort column
     */
    public static final String ORDER_BY_COLUMN = "orderByColumn";

    /**
     * Sorting direction "desc" or "asc".
     */
    public static final String IS_ASC = "isAsc";

    /**
     * Paging parameter rationalization
     */
    public static final String REASONABLE = "reasonable";

    /**
     * Encapsulate paging object
     */
    public static PageDomain getPageDomain()
    {
        PageDomain pageDomain = new PageDomain();
        pageDomain.setPageNum(Convert.toInt(ServletUtils.getParameter(PAGE_NUM), 1));
        pageDomain.setPageSize(Convert.toInt(ServletUtils.getParameter(PAGE_SIZE), 10));
        pageDomain.setOrderByColumn(ServletUtils.getParameter(ORDER_BY_COLUMN));
        pageDomain.setIsAsc(ServletUtils.getParameter(IS_ASC));
        pageDomain.setReasonable(ServletUtils.getParameterToBool(REASONABLE));
        return pageDomain;
    }

    public static PageDomain buildPageRequest()
    {
        return getPageDomain();
    }
}
