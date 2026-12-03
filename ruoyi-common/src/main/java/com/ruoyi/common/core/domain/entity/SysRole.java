package com.ruoyi.common.core.domain.entity;

import java.util.Set;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Role table sys_role
 * 
 * @author ruoyi
 */
public class SysRole extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Role ID */
    @Excel(importNames = {"\u89d2\u8272\u5e8f\u53f7"}, name = "Role ID", cellType = ColumnType.NUMERIC)
    private Long roleId;

    /** Role name */
    @Excel(importNames = {"\u89d2\u8272\u540d\u79f0"}, name = "Role name")
    private String roleName;

    /** Role permissions */
    @Excel(importNames = {"\u89d2\u8272\u6743\u9650"}, name = "Role permission")
    private String roleKey;

    /** Role sorting */
    @Excel(importNames = {"\u89d2\u8272\u6392\u5e8f"}, name = "Role order")
    private Integer roleSort;

    /** Data scope (1: all data; 2: custom scope; 3: current department; 4: current department and descendants; 5: current user only) */
    @Excel(importNames = {"\u6570\u636e\u8303\u56f4"}, importConverterExp = "1=\u6240\u6709\u6570\u636e\u6743\u9650,2=\u81ea\u5b9a\u4e49\u6570\u636e\u6743\u9650,3=\u672c\u90e8\u95e8\u6570\u636e\u6743\u9650,4=\u672c\u90e8\u95e8\u53ca\u4ee5\u4e0b\u6570\u636e\u6743\u9650,5=\u4ec5\u672c\u4eba\u6570\u636e\u6743\u9650", name = "Data scope", readConverterExp = "1=All data,2=Custom scope,3=Current department,4=Current department and descendants,5=Current user only")
    private String dataScope;

    /** Whether the menu tree selection items are displayed in association (0: parent and child are not displayed in association with each other; 1: parent and child are displayed in association with each other) */
    private boolean menuCheckStrictly;

    /** Whether department tree selection items are displayed in association (0: parent and child are not displayed in association with each other; 1: parent and child are displayed in association with each other) */
    private boolean deptCheckStrictly;

    /** Role status (0 active, 1 disabled) */
    @Excel(importNames = {"\u89d2\u8272\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u505c\u7528", name = "Role status", readConverterExp = "0=Active,1=Disabled")
    private String status;

    /** Deletion flag (0 represents existence, 2 represents deletion) */
    private String delFlag;

    /** Whether this role ID exists for the user. It does not exist by default. */
    private boolean flag = false;

    /** menu group */
    private Long[] menuIds;

    /** Department Group (Data Permissions) */
    private Long[] deptIds;

    /** Role menu permissions */
    private Set<String> permissions;

    public SysRole()
    {

    }

    public SysRole(Long roleId)
    {
        this.roleId = roleId;
    }

    public Long getRoleId()
    {
        return roleId;
    }

    public void setRoleId(Long roleId)
    {
        this.roleId = roleId;
    }

    public boolean isAdmin()
    {
        return isAdmin(this.roleId);
    }

    public static boolean isAdmin(Long roleId)
    {
        return roleId != null && 1L == roleId;
    }

    @NotBlank(message = "Role name is required")
    @Size(min = 0, max = 30, message = "Role name must not exceed 30 characters")
    public String getRoleName()
    {
        return roleName;
    }

    public void setRoleName(String roleName)
    {
        this.roleName = roleName;
    }

    @NotBlank(message = "Permission string is required")
    @Size(min = 0, max = 100, message = "Permission string must not exceed 100 characters")
    public String getRoleKey()
    {
        return roleKey;
    }

    public void setRoleKey(String roleKey)
    {
        this.roleKey = roleKey;
    }

    @NotNull(message = "Display order is required")
    public Integer getRoleSort()
    {
        return roleSort;
    }

    public void setRoleSort(Integer roleSort)
    {
        this.roleSort = roleSort;
    }

    public String getDataScope()
    {
        return dataScope;
    }

    public void setDataScope(String dataScope)
    {
        this.dataScope = dataScope;
    }

    public boolean isMenuCheckStrictly()
    {
        return menuCheckStrictly;
    }

    public void setMenuCheckStrictly(boolean menuCheckStrictly)
    {
        this.menuCheckStrictly = menuCheckStrictly;
    }

    public boolean isDeptCheckStrictly()
    {
        return deptCheckStrictly;
    }

    public void setDeptCheckStrictly(boolean deptCheckStrictly)
    {
        this.deptCheckStrictly = deptCheckStrictly;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public boolean isFlag()
    {
        return flag;
    }

    public void setFlag(boolean flag)
    {
        this.flag = flag;
    }

    public Long[] getMenuIds()
    {
        return menuIds;
    }

    public void setMenuIds(Long[] menuIds)
    {
        this.menuIds = menuIds;
    }

    public Long[] getDeptIds()
    {
        return deptIds;
    }

    public void setDeptIds(Long[] deptIds)
    {
        this.deptIds = deptIds;
    }

    public Set<String> getPermissions()
    {
        return permissions;
    }

    public void setPermissions(Set<String> permissions)
    {
        this.permissions = permissions;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("roleId", getRoleId())
            .append("roleName", getRoleName())
            .append("roleKey", getRoleKey())
            .append("roleSort", getRoleSort())
            .append("dataScope", getDataScope())
            .append("menuCheckStrictly", isMenuCheckStrictly())
            .append("deptCheckStrictly", isDeptCheckStrictly())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
