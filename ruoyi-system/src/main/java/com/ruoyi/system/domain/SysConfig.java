package com.ruoyi.system.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Parameter configuration table sys_config
 *
 * @author ruoyi
 */
public class SysConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Parameter primary key */
    @Excel(importNames = {"\u53c2\u6570\u4e3b\u952e"}, name = "Parameter ID", cellType = ColumnType.NUMERIC)
    private Long configId;

    /** Parameter name */
    @Excel(importNames = {"\u53c2\u6570\u540d\u79f0"}, name = "Parameter name")
    private String configName;

    /** Parameter key name */
    @Excel(importNames = {"\u53c2\u6570\u952e\u540d"}, name = "Parameter key")
    private String configKey;

    /** Parameter key value */
    @Excel(importNames = {"\u53c2\u6570\u952e\u503c"}, name = "Parameter value")
    private String configValue;

    /** Built-in system (Y Yes N No) */
    @Excel(importNames = {"\u7cfb\u7edf\u5185\u7f6e"}, importConverterExp = "Y=\u662f,N=\u5426", name = "Built-in", readConverterExp = "Y=Yes,N=No")
    private String configType;

    public Long getConfigId()
    {
        return configId;
    }

    public void setConfigId(Long configId)
    {
        this.configId = configId;
    }

    @NotBlank(message = "Parameter name must not be blank")
    @Size(min = 0, max = 100, message = "Parameter name must not exceed 100 characters")
    public String getConfigName()
    {
        return configName;
    }

    public void setConfigName(String configName)
    {
        this.configName = configName;
    }

    @NotBlank(message = "Parameter key must not be blank")
    @Size(min = 0, max = 100, message = "Parameter key must not exceed 100 characters")
    public String getConfigKey()
    {
        return configKey;
    }

    public void setConfigKey(String configKey)
    {
        this.configKey = configKey;
    }

    @NotBlank(message = "Parameter value must not be blank")
    @Size(min = 0, max = 500, message = "Parameter value must not exceed 500 characters")
    public String getConfigValue()
    {
        return configValue;
    }

    public void setConfigValue(String configValue)
    {
        this.configValue = configValue;
    }

    public String getConfigType()
    {
        return configType;
    }

    public void setConfigType(String configType)
    {
        this.configType = configType;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("configId", getConfigId())
            .append("configName", getConfigName())
            .append("configKey", getConfigKey())
            .append("configValue", getConfigValue())
            .append("configType", getConfigType())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
