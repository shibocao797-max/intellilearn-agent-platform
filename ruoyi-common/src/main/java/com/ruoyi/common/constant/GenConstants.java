package com.ruoyi.common.constant;

/**
 * Code generation common constants
 * 
 * @author ruoyi
 */
public class GenConstants
{
    /** Single table (add, delete, modify, query) */
    public static final String TPL_CRUD = "crud";

    /** Tree table (add, delete, modify, query) */
    public static final String TPL_TREE = "tree";

    /** Master and child tables (add, delete, modify, query) */
    public static final String TPL_SUB = "sub";

    /** tree encoding field */
    public static final String TREE_CODE = "treeCode";

    /** tree parent encoding field */
    public static final String TREE_PARENT_CODE = "treeParentCode";

    /** tree name field */
    public static final String TREE_NAME = "treeName";

    /** Upper level menu ID field */
    public static final String PARENT_MENU_ID = "parentMenuId";

    /** Parent menu name field */
    public static final String PARENT_MENU_NAME = "parentMenuName";

    /** Generate details page switch */
    public static final String GEN_VIEW = "genView";

    /** Database string type */
    public static final String[] COLUMNTYPE_STR = { "char", "varchar", "nvarchar", "varchar2" };

    /** Database text type */
    public static final String[] COLUMNTYPE_TEXT = { "tinytext", "text", "mediumtext", "longtext" };

    /** Database time type */
    public static final String[] COLUMNTYPE_TIME = { "datetime", "time", "date", "timestamp" };

    /** Database numeric type */
    public static final String[] COLUMNTYPE_NUMBER = { "tinyint", "smallint", "mediumint", "int", "number", "integer",
            "bit", "bigint", "float", "double", "decimal" };

    /** The page does not require editing fields */
    public static final String[] COLUMNNAME_NOT_EDIT = { "id", "create_by", "create_time", "del_flag" };

    /** List fields that do not need to be displayed on the page */
    public static final String[] COLUMNNAME_NOT_LIST = { "id", "create_by", "create_time", "del_flag", "update_by",
            "update_time" };

    /** The page does not require query fields */
    public static final String[] COLUMNNAME_NOT_QUERY = { "id", "create_by", "create_time", "del_flag", "update_by",
            "update_time", "remark" };

    /** Entity base class field */
    public static final String[] BASE_ENTITY = { "createBy", "createTime", "updateBy", "updateTime", "remark" };

    /** Tree base class field */
    public static final String[] TREE_ENTITY = { "parentName", "parentId", "orderNum", "ancestors", "children" };

    /** text box */
    public static final String HTML_INPUT = "input";

    /** text field */
    public static final String HTML_TEXTAREA = "textarea";

    /** drop down box */
    public static final String HTML_SELECT = "select";

    /** radio button */
    public static final String HTML_RADIO = "radio";

    /** checkbox */
    public static final String HTML_CHECKBOX = "checkbox";

    /** date control */
    public static final String HTML_DATETIME = "datetime";

    /** Image upload control */
    public static final String HTML_IMAGE_UPLOAD = "imageUpload";

    /** File upload control */
    public static final String HTML_FILE_UPLOAD = "fileUpload";

    /** Rich text control */
    public static final String HTML_EDITOR = "editor";

    /** string type */
    public static final String TYPE_STRING = "String";

    /** integer */
    public static final String TYPE_INTEGER = "Integer";

    /** long integer */
    public static final String TYPE_LONG = "Long";

    /** floating point */
    public static final String TYPE_DOUBLE = "Double";

    /** High-precision calculation type */
    public static final String TYPE_BIGDECIMAL = "BigDecimal";

    /** time type */
    public static final String TYPE_DATE = "Date";

    /** fuzzy query */
    public static final String QUERY_LIKE = "LIKE";

    /** Equality query */
    public static final String QUERY_EQ = "EQ";

    /** need */
    public static final String REQUIRE = "1";
}
