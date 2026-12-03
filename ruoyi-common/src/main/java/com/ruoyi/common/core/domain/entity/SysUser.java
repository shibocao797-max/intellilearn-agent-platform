package com.ruoyi.common.core.domain.entity;

import java.util.Date;
import java.util.List;
import jakarta.validation.constraints.*;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.annotation.Excel.Type;
import com.ruoyi.common.annotation.Excels;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.constant.UserType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.xss.Xss;

/**
 * User object sys_user
 * 
 * @author ruoyi
 */
public class SysUser extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** User ID */
    @Excel(name = "User ID", type = Type.EXPORT, cellType = ColumnType.NUMERIC, prompt = "User number")
    private Long userId;

    /** Department ID */
    @Excel(importNames = {"\u90e8\u95e8\u7f16\u53f7"}, name = "Department ID", type = Type.IMPORT)
    private Long deptId;

    /** User account */
    @Excel(importNames = {"\u767b\u5f55\u540d\u79f0"}, name = "Login name")
    private String userName;

    /** User nickname */
    @Excel(importNames = {"\u7528\u6237\u540d\u79f0"}, name = "User name")
    private String nickName;

    /** User email */
    @Excel(importNames = {"\u7528\u6237\u90ae\u7bb1"}, name = "User email")
    private String email;

    /** Mobile phone number */
    @Excel(importNames = {"\u624b\u673a\u53f7\u7801"}, name = "Phone number", cellType = ColumnType.TEXT)
    private String phonenumber;

    /** User gender */
    @Excel(importNames = {"\u7528\u6237\u6027\u522b"}, importConverterExp = "0=\u7537,1=\u5973,2=\u672a\u77e5", name = "Gender", readConverterExp = "0=Male,1=Female,2=Unknown")
    private String sex;

    /** User avatar */
    private String avatar;

    /** Password */
    private String password;

    /** Account status (0 normal, 1 disabled) */
    @Excel(importNames = {"\u8d26\u53f7\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u505c\u7528", name = "Account status", readConverterExp = "0=Active,1=Disabled")
    private String status;

    /** Deletion flag (0 represents existence, 2 represents deletion) */
    private String delFlag;

    /** Last login IP */
    @Excel(name = "Last login IP", type = Type.EXPORT)
    private String loginIp;

    /** Last login time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "Last login time", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss", type = Type.EXPORT)
    private Date loginDate;

    /** Password last updated time */
    private Date pwdUpdateDate;

    /** User type (00 system administrator 01 ordinary user) */
    private String userType;

    /** Department object */
    @Excels({
        @Excel(name = "Department name", targetAttr = "deptName", type = Type.EXPORT),
        @Excel(name = "Department owner", targetAttr = "leader", type = Type.EXPORT)
    })
    private SysDept dept;

    /** role object */
    private List<SysRole> roles;

    /** role group */
    private Long[] roleIds;

    /** job group */
    private Long[] postIds;

    /** Role ID */
    private Long roleId;

    public SysUser()
    {

    }

    public SysUser(Long userId)
    {
        this.userId = userId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public boolean isAdmin()
    {
        return UserType.isAdmin(this.userType) || SecurityUtils.isAdmin(this.userId);
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    @Xss(message = "User nickname must not contain script characters")
    @Size(min = 0, max = 30, message = "User nickname must not exceed 30 characters")
    public String getNickName()
    {
        return nickName;
    }

    public void setNickName(String nickName)
    {
        this.nickName = nickName;
    }

    @Xss(message = "User account must not contain script characters")
    @NotBlank(message = "User account is required")
    @Size(min = 0, max = 30, message = "User account must not exceed 30 characters")
    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    @Email(message = "Invalid email address")
    @Size(min = 0, max = 50, message = "Email address must not exceed 50 characters")
    public String getEmail()
    {
        return email;
    }

    public void setEmail(String email)
    {
        this.email = email;
    }

    @Size(min = 0, max = 11, message = "Phone number must not exceed 11 characters")
    public String getPhonenumber()
    {
        return phonenumber;
    }

    public void setPhonenumber(String phonenumber)
    {
        this.phonenumber = phonenumber;
    }

    public String getSex()
    {
        return sex;
    }

    public void setSex(String sex)
    {
        this.sex = sex;
    }

    public String getAvatar()
    {
        return avatar;
    }

    public void setAvatar(String avatar)
    {
        this.avatar = avatar;
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public String getPassword()
    {
        return password;
    }

    public void setPassword(String password)
    {
        this.password = password;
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

    public String getLoginIp()
    {
        return loginIp;
    }

    public void setLoginIp(String loginIp)
    {
        this.loginIp = loginIp;
    }

    public Date getLoginDate()
    {
        return loginDate;
    }

    public void setLoginDate(Date loginDate)
    {
        this.loginDate = loginDate;
    }

    public Date getPwdUpdateDate()
    {
        return pwdUpdateDate;
    }

    public void setPwdUpdateDate(Date pwdUpdateDate)
    {
        this.pwdUpdateDate = pwdUpdateDate;
    }

    public String getUserType()
    {
        return userType;
    }

    public void setUserType(String userType)
    {
        this.userType = userType;
    }

    public SysDept getDept()
    {
        return dept;
    }

    public void setDept(SysDept dept)
    {
        this.dept = dept;
    }

    public List<SysRole> getRoles()
    {
        return roles;
    }

    public void setRoles(List<SysRole> roles)
    {
        this.roles = roles;
    }

    public Long[] getRoleIds()
    {
        return roleIds;
    }

    public void setRoleIds(Long[] roleIds)
    {
        this.roleIds = roleIds;
    }

    public Long[] getPostIds()
    {
        return postIds;
    }

    public void setPostIds(Long[] postIds)
    {
        this.postIds = postIds;
    }

    public Long getRoleId()
    {
        return roleId;
    }

    public void setRoleId(Long roleId)
    {
        this.roleId = roleId;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("userId", getUserId())
            .append("deptId", getDeptId())
            .append("userName", getUserName())
            .append("nickName", getNickName())
            .append("email", getEmail())
            .append("phonenumber", getPhonenumber())
            .append("sex", getSex())
            .append("avatar", getAvatar())
            .append("password", getPassword())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("loginIp", getLoginIp())
            .append("loginDate", getLoginDate())
            .append("pwdUpdateDate", getPwdUpdateDate())
            .append("userType", getUserType())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .append("dept", getDept())
            .toString();
    }
}
