package com.ruoyi.common.enums;

/**
 * User status
 * 
 * @author ruoyi
 */
public enum UserStatus
{
    OK("0", "Active"), DISABLE("1", "Disabled"), DELETED("2", "Deleted");

    private final String code;
    private final String info;

    UserStatus(String code, String info)
    {
        this.code = code;
        this.info = info;
    }

    public String getCode()
    {
        return code;
    }

    public String getInfo()
    {
        return info;
    }
}
