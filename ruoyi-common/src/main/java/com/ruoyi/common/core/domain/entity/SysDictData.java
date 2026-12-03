package com.ruoyi.common.core.domain.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Dictionary data table sys_dict_data
 * 
 * @author ruoyi
 */
public class SysDictData extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** dictionary encoding */
    @Excel(importNames = {"\u5b57\u5178\u7f16\u7801"}, name = "Dictionary ID", cellType = ColumnType.NUMERIC)
    private Long dictCode;

    /** Dictionary sort */
    @Excel(importNames = {"\u5b57\u5178\u6392\u5e8f"}, name = "Dictionary order", cellType = ColumnType.NUMERIC)
    private Long dictSort;

    /** dictionary tag */
    @Excel(importNames = {"\u5b57\u5178\u6807\u7b7e"}, name = "Dictionary label")
    private String dictLabel;

    /** Dictionary key */
    @Excel(importNames = {"\u5b57\u5178\u952e\u503c"}, name = "Dictionary value")
    private String dictValue;

    /** dictionary type */
    @Excel(importNames = {"\u5b57\u5178\u7c7b\u578b"}, name = "Dictionary types")
    private String dictType;

    /** Style properties (other style extensions) */
    private String cssClass;

    /** table dictionary style */
    private String listClass;

    /** Is it the default (Y is yes, N is no) */
    @Excel(importNames = {"\u662f\u5426\u9ed8\u8ba4"}, importConverterExp = "Y=\u662f,N=\u5426", name = "Default entry", readConverterExp = "Y=Yes,N=No")
    private String isDefault;

    /** Status (0 normal 1 disabled) */
    @Excel(importNames = {"\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u505c\u7528", name = "Status", readConverterExp = "0=Active,1=Disabled")
    private String status;

    public Long getDictCode()
    {
        return dictCode;
    }

    public void setDictCode(Long dictCode)
    {
        this.dictCode = dictCode;
    }

    public Long getDictSort()
    {
        return dictSort;
    }

    public void setDictSort(Long dictSort)
    {
        this.dictSort = dictSort;
    }

    @NotBlank(message = "Dictionary label is required")
    @Size(min = 0, max = 100, message = "Dictionary label must not exceed 100 characters")
    public String getDictLabel()
    {
        return dictLabel;
    }

    public void setDictLabel(String dictLabel)
    {
        this.dictLabel = dictLabel;
    }

    @NotBlank(message = "Dictionary value is required")
    @Size(min = 0, max = 100, message = "Dictionary value must not exceed 100 characters")
    public String getDictValue()
    {
        return dictValue;
    }

    public void setDictValue(String dictValue)
    {
        this.dictValue = dictValue;
    }

    @NotBlank(message = "Dictionary type is required")
    @Size(min = 0, max = 100, message = "Dictionary type must not exceed 100 characters")
    public String getDictType()
    {
        return dictType;
    }

    public void setDictType(String dictType)
    {
        this.dictType = dictType;
    }

    @Size(min = 0, max = 100, message = "Style must not exceed 100 characters")
    public String getCssClass()
    {
        return cssClass;
    }

    public void setCssClass(String cssClass)
    {
        this.cssClass = cssClass;
    }

    public String getListClass()
    {
        return listClass;
    }

    public void setListClass(String listClass)
    {
        this.listClass = listClass;
    }

    public boolean getDefault()
    {
        return UserConstants.YES.equals(this.isDefault);
    }

    public String getIsDefault()
    {
        return isDefault;
    }

    public void setIsDefault(String isDefault)
    {
        this.isDefault = isDefault;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }
    
    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("dictCode", getDictCode())
            .append("dictSort", getDictSort())
            .append("dictLabel", getDictLabel())
            .append("dictValue", getDictValue())
            .append("dictType", getDictType())
            .append("cssClass", getCssClass())
            .append("listClass", getListClass())
            .append("isDefault", getIsDefault())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
