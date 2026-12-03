package com.ruoyi.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.math.BigDecimal;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import com.ruoyi.common.utils.poi.ExcelHandlerAdapter;

/**
 * Customized export of Excel data annotations
 * 
 * @author ruoyi
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Excel
{
    /**
     * Sort in excel when exporting
     */
    public int sort() default Integer.MAX_VALUE;

    /**
     * Export to the name . in Excel
     */
    public String name() default "";

    /**
     * Additional header names accepted during import; exports always use name.
     */
    public String[] importNames() default {};

    /**
     * Date format , such as : yyyy-MM-dd
     */
    public String dateFormat() default "";

    /**
     * If it is a dictionary type, please set the type value of the dictionary ( such as : sys_user_sex)
     */
    public String dictType() default "";

    /**
     * Read the content and convert it into an expression ( such as : 0= male ,1= female ,2= unknown )
     */
    public String readConverterExp() default "";

    /**
     * Additional value mappings accepted during import only.
     */
    public String importConverterExp() default "";

    /**
     * Delimiter, read the contents of the string group
     */
    public String separator() default ",";

    /**
     * BigDecimal precision default :-1( default not enabled BigDecimal format )
     */
    public int scale() default -1;

    /**
     * BigDecimal rounding rule default :BigDecimal.ROUND_HALF_EVEN
     */
    @SuppressWarnings("deprecation")
    public int roundingMode() default BigDecimal.ROUND_HALF_EVEN;

    /**
     * Height of each column in excel when exporting
     */
    public double height() default 14;

    /**
     * Width of each column in excel when exporting
     */
    public double width() default 16;

    /**
     * The text suffix , such as % 90 becomes 90%
     */
    public String suffix() default "";

    /**
     * Default value of , field when value is empty
     */
    public String defaultValue() default "";

    /**
     * Prompt message
     */
    public String prompt() default "";

    /**
     * Whether to allow content to wrap
     */
    public boolean wrapText() default false;

    /**
     * Settings can only select column content that cannot be entered .
     */
    public String[] combo() default {};

    /**
     * Whether to read data from the dictionary to combo,. By default, , is not read. If it is read, the dictType annotation . needs to be set.
     */
    public boolean comboReadDict() default false;

    /**
     * Is it necessary to vertically merge cells , to meet the demand : contains list set cell )
     */
    public boolean needMerge() default false;

    /**
     * Whether to export data , to meet demand : Sometimes we need to export a template , This is required for the title but the content needs to be filled in manually by the user .
     */
    public boolean isExport() default true;

    /**
     * The attribute name , in another class supports multi-level acquisition. , is separated by decimal points.
     */
    public String targetAttr() default "";

    /**
     * Whether to automatically add a line of statistical data , to the end for the total sum
     */
    public boolean isStatistics() default false;

    /**
     * Export type (0 number 1 string 2 picture)
     */
    public ColumnType cellType() default ColumnType.STRING;

    /**
     * Export column header background color
     */
    public IndexedColors headerBackgroundColor() default IndexedColors.GREY_50_PERCENT;

    /**
     * Export column header font color
     */
    public IndexedColors headerColor() default IndexedColors.WHITE;

    /**
     * Export cell background color
     */
    public IndexedColors backgroundColor() default IndexedColors.WHITE;

    /**
     * Export cell font color
     */
    public IndexedColors color() default IndexedColors.BLACK;

    /**
     * Export field alignment
     */
    public HorizontalAlignment align() default HorizontalAlignment.CENTER;

    /**
     * Custom data processor
     */
    public Class<?> handler() default ExcelHandlerAdapter.class;

    /**
     * Custom data processor parameters
     */
    public String[] args() default {};

    /**
     * Field type (0: export and import; 1: export only; 2: import only)
     */
    Type type() default Type.ALL;

    public enum Type
    {
        ALL(0), EXPORT(1), IMPORT(2);
        private final int value;

        Type(int value)
        {
            this.value = value;
        }

        public int value()
        {
            return this.value;
        }
    }

    public enum ColumnType
    {
        NUMERIC(0), STRING(1), IMAGE(2), TEXT(3);
        private final int value;

        ColumnType(int value)
        {
            this.value = value;
        }

        public int value()
        {
            return this.value;
        }
    }
}
