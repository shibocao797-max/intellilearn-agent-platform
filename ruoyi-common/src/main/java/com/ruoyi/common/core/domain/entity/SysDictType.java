package com.ruoyi.common.core.domain.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Dictionary type table sys_dict_type
 * 
 * @author ruoyi
 */
public class SysDictType extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** dictionary primary key */
    @Excel(importNames = {"\u5b57\u5178\u4e3b\u952e"}, name = "Dictionary primary key", cellType = ColumnType.NUMERIC)
    private Long dictId;

    /** Dictionary name */
    @Excel(importNames = {"\u5b57\u5178\u540d\u79f0"}, name = "Dictionary name")
    private String dictName;

    /** dictionary type */
    @Excel(importNames = {"\u5b57\u5178\u7c7b\u578b"}, name = "Dictionary types")
    private String dictType;

    /** Status (0 normal 1 disabled) */
    @Excel(importNames = {"\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u505c\u7528", name = "Status", readConverterExp = "0=Active,1=Disabled")
    private String status;

    public Long getDictId()
    {
        return dictId;
    }

    public void setDictId(Long dictId)
    {
        this.dictId = dictId;
    }

    @NotBlank(message = "Dictionary name is required")
    @Size(min = 0, max = 100, message = "Dictionary type name must not exceed 100 characters")
    public String getDictName()
    {
        return dictName;
    }

    public void setDictName(String dictName)
    {
        this.dictName = dictName;
    }

    @NotBlank(message = "Dictionary type is required")
    @Size(min = 0, max = 100, message = "Dictionary type must not exceed 100 characters")
    @Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "Dictionary type must start with a lowercase letter and contain only lowercase letters, digits and underscores")
    public String getDictType()
    {
        return dictType;
    }

    public void setDictType(String dictType)
    {
        this.dictType = dictType;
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
            .append("dictId", getDictId())
            .append("dictName", getDictName())
            .append("dictType", getDictType())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
