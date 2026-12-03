package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * System access record table sys_logininfor
 *
 * @author ruoyi
 */
public class SysLogininfor extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    @Excel(importNames = {"\u5e8f\u53f7"}, name = "ID", cellType = ColumnType.NUMERIC)
    private Long infoId;

    /** User account */
    @Excel(importNames = {"\u7528\u6237\u8d26\u53f7"}, name = "User account")
    private String userName;

    /** Login status 0 Success 1 failed */
    @Excel(importNames = {"\u767b\u5f55\u72b6\u6001"}, importConverterExp = "0=\u6210\u529f,1=\u5931\u8d25", name = "Login status", readConverterExp = "0=Success,1=Failure")
    private String status;

    /** Login IP Address */
    @Excel(importNames = {"\u767b\u5f55\u5730\u5740"}, name = "Login address")
    private String ipaddr;

    /** Login location */
    @Excel(importNames = {"\u767b\u5f55\u5730\u70b9"}, name = "Login location")
    private String loginLocation;

    /** Browser Type */
    @Excel(importNames = {"\u6d4f\u89c8\u5668"}, name = "Browser")
    private String browser;

    /** Operating system */
    @Excel(importNames = {"\u64cd\u4f5c\u7cfb\u7edf"}, name = "Operating system")
    private String os;

    /** Prompt message */
    @Excel(importNames = {"\u63d0\u793a\u6d88\u606f"}, name = "Message")
    private String msg;

    /** Access time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(importNames = {"\u8bbf\u95ee\u65f6\u95f4"}, name = "Access time", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date loginTime;

    public Long getInfoId()
    {
        return infoId;
    }

    public void setInfoId(Long infoId)
    {
        this.infoId = infoId;
    }

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getIpaddr()
    {
        return ipaddr;
    }

    public void setIpaddr(String ipaddr)
    {
        this.ipaddr = ipaddr;
    }

    public String getLoginLocation()
    {
        return loginLocation;
    }

    public void setLoginLocation(String loginLocation)
    {
        this.loginLocation = loginLocation;
    }

    public String getBrowser()
    {
        return browser;
    }

    public void setBrowser(String browser)
    {
        this.browser = browser;
    }

    public String getOs()
    {
        return os;
    }

    public void setOs(String os)
    {
        this.os = os;
    }

    public String getMsg()
    {
        return msg;
    }

    public void setMsg(String msg)
    {
        this.msg = msg;
    }

    public Date getLoginTime()
    {
        return loginTime;
    }

    public void setLoginTime(Date loginTime)
    {
        this.loginTime = loginTime;
    }
}
