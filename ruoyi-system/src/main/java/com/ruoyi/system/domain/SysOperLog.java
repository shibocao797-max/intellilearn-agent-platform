package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Operation log record table oper_log
 *
 * @author ruoyi
 */
public class SysOperLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Log primary key */
    @Excel(importNames = {"\u64cd\u4f5c\u5e8f\u53f7"}, name = "Operation ID", cellType = ColumnType.NUMERIC)
    private Long operId;

    /** Operation module */
    @Excel(importNames = {"\u64cd\u4f5c\u6a21\u5757"}, name = "Operation module")
    private String title;

    /** Business Type (0 Others 1 New 2 Modify 3 Delete) */
    @Excel(importNames = {"\u4e1a\u52a1\u7c7b\u578b"}, importConverterExp = "0=\u5176\u5b83,1=\u65b0\u589e,2=\u4fee\u6539,3=\u5220\u9664,4=\u6388\u6743,5=\u5bfc\u51fa,6=\u5bfc\u5165,7=\u5f3a\u9000,8=\u751f\u6210\u4ee3\u7801,9=\u6e05\u7a7a\u6570\u636e", name = "Business type", readConverterExp = "0=Other,1=Create,2=Update,3=Delete,4=Authorize,5=Export,6=Import,7=Force logout,8=Generate code,9=Clear data")
    private Integer businessType;

    /** Business Type array */
    private Integer[] businessTypes;

    /** Request method */
    @Excel(importNames = {"\u8bf7\u6c42\u65b9\u6cd5"}, name = "Request method")
    private String method;

    /** Request method */
    @Excel(importNames = {"\u8bf7\u6c42\u65b9\u5f0f"}, name = "Request type")
    private String requestMethod;

    /** Operation category (0 Others 1 Backend user 2 Mobile users) */
    @Excel(importNames = {"\u64cd\u4f5c\u7c7b\u522b"}, importConverterExp = "0=\u5176\u5b83,1=\u540e\u53f0\u7528\u6237,2=\u624b\u673a\u7aef\u7528\u6237", name = "Operator category", readConverterExp = "0=Other,1=Admin user,2=Mobile user")
    private Integer operatorType;

    /** Operator */
    @Excel(importNames = {"\u64cd\u4f5c\u4eba\u5458"}, name = "Operator")
    private String operName;

    /** Department name */
    @Excel(importNames = {"\u90e8\u95e8\u540d\u79f0"}, name = "Department name")
    private String deptName;

    /** Request url */
    @Excel(importNames = {"\u8bf7\u6c42\u5730\u5740"}, name = "Request URL")
    private String operUrl;

    /** Operation address */
    @Excel(importNames = {"\u64cd\u4f5c\u5730\u5740"}, name = "Operation address")
    private String operIp;

    /** Operating location */
    @Excel(importNames = {"\u64cd\u4f5c\u5730\u70b9"}, name = "Operation location")
    private String operLocation;

    /** Request parameters */
    @Excel(importNames = {"\u8bf7\u6c42\u53c2\u6570"}, name = "Request parameters")
    private String operParam;

    /** Return parameters */
    @Excel(importNames = {"\u8fd4\u56de\u53c2\u6570"}, name = "Response parameters")
    private String jsonResult;

    /** Operation status (0 Active 1 Exception) */
    @Excel(importNames = {"\u72b6\u6001"}, importConverterExp = "0=\u6b63\u5e38,1=\u5f02\u5e38", name = "Status", readConverterExp = "0=Normal,1=Error")
    private Integer status;

    /** Error message */
    @Excel(importNames = {"\u9519\u8bef\u6d88\u606f"}, name = "Error message")
    private String errorMsg;

    /** Operation time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(importNames = {"\u64cd\u4f5c\u65f6\u95f4"}, name = "Operation time", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date operTime;

    /** Elapsed time */
    @Excel(importNames = {"\u6d88\u8017\u65f6\u95f4"}, name = "Elapsed time", suffix = "ms")
    private Long costTime;

    public Long getOperId()
    {
        return operId;
    }

    public void setOperId(Long operId)
    {
        this.operId = operId;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public Integer getBusinessType()
    {
        return businessType;
    }

    public void setBusinessType(Integer businessType)
    {
        this.businessType = businessType;
    }

    public Integer[] getBusinessTypes()
    {
        return businessTypes;
    }

    public void setBusinessTypes(Integer[] businessTypes)
    {
        this.businessTypes = businessTypes;
    }

    public String getMethod()
    {
        return method;
    }

    public void setMethod(String method)
    {
        this.method = method;
    }

    public String getRequestMethod()
    {
        return requestMethod;
    }

    public void setRequestMethod(String requestMethod)
    {
        this.requestMethod = requestMethod;
    }

    public Integer getOperatorType()
    {
        return operatorType;
    }

    public void setOperatorType(Integer operatorType)
    {
        this.operatorType = operatorType;
    }

    public String getOperName()
    {
        return operName;
    }

    public void setOperName(String operName)
    {
        this.operName = operName;
    }

    public String getDeptName()
    {
        return deptName;
    }

    public void setDeptName(String deptName)
    {
        this.deptName = deptName;
    }

    public String getOperUrl()
    {
        return operUrl;
    }

    public void setOperUrl(String operUrl)
    {
        this.operUrl = operUrl;
    }

    public String getOperIp()
    {
        return operIp;
    }

    public void setOperIp(String operIp)
    {
        this.operIp = operIp;
    }

    public String getOperLocation()
    {
        return operLocation;
    }

    public void setOperLocation(String operLocation)
    {
        this.operLocation = operLocation;
    }

    public String getOperParam()
    {
        return operParam;
    }

    public void setOperParam(String operParam)
    {
        this.operParam = operParam;
    }

    public String getJsonResult()
    {
        return jsonResult;
    }

    public void setJsonResult(String jsonResult)
    {
        this.jsonResult = jsonResult;
    }

    public Integer getStatus()
    {
        return status;
    }

    public void setStatus(Integer status)
    {
        this.status = status;
    }

    public String getErrorMsg()
    {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg)
    {
        this.errorMsg = errorMsg;
    }

    public Date getOperTime()
    {
        return operTime;
    }

    public void setOperTime(Date operTime)
    {
        this.operTime = operTime;
    }

    public Long getCostTime()
    {
        return costTime;
    }

    public void setCostTime(Long costTime)
    {
        this.costTime = costTime;
    }
}
