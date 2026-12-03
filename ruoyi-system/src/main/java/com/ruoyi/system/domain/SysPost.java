package com.ruoyi.system.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Position table sys_post
 *
 * @author ruoyi
 */
public class SysPost extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Position number */
    @Excel(importNames = {"\u5c97\u4f4d\u5e8f\u53f7"}, name = "Position ID", cellType = ColumnType.NUMERIC)
    private Long postId;

    /** Position code */
    @Excel(importNames = {"\u5c97\u4f4d\u7f16\u7801"}, name = "Position code")
    private String postCode;

    /** Position name */
    @Excel(importNames = {"\u5c97\u4f4d\u540d\u79f0"}, name = "Position name")
    private String postName;

    /** Position sort order */
    @Excel(importNames = {"\u5c97\u4f4d\u6392\u5e8f"}, name = "Position order")
    private Integer postSort;

    /** Status (0 Active 1 Disabled) */
    @Excel(importNames = {"\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u505c\u7528", name = "Status", readConverterExp = "0=Normal,1=Disabled")
    private String status;

    /** Whether the user has this position identification Default does not exist */
    private boolean flag = false;

    public Long getPostId()
    {
        return postId;
    }

    public void setPostId(Long postId)
    {
        this.postId = postId;
    }

    @NotBlank(message = "Position code must not be blank")
    @Size(min = 0, max = 64, message = "Position code must not exceed 64 characters")
    public String getPostCode()
    {
        return postCode;
    }

    public void setPostCode(String postCode)
    {
        this.postCode = postCode;
    }

    @NotBlank(message = "Position name must not be blank")
    @Size(min = 0, max = 50, message = "Position name must not exceed 50 characters")
    public String getPostName()
    {
        return postName;
    }

    public void setPostName(String postName)
    {
        this.postName = postName;
    }

    @NotNull(message = "Display order must not be empty")
    public Integer getPostSort()
    {
        return postSort;
    }

    public void setPostSort(Integer postSort)
    {
        this.postSort = postSort;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public boolean isFlag()
    {
        return flag;
    }

    public void setFlag(boolean flag)
    {
        this.flag = flag;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("postId", getPostId())
            .append("postCode", getPostCode())
            .append("postName", getPostName())
            .append("postSort", getPostSort())
            .append("status", getStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
