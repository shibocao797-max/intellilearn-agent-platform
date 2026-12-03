package com.ruoyi.common.constant;

/**
 * User type constant
 *
 * @author ruoyi
 */
public class UserType
{
    /** system administrator */
    public static final String ADMIN = "00";

    /** Ordinary user */
    public static final String USER = "01";

    // Subsequent expansion:
    // public static final String TEACHER = "02";
    // public static final String STUDENT = "03";

    /** Determine whether it is an administrator */
    public static boolean isAdmin(String userType)
    {
        return ADMIN.equals(userType);
    }
}
