package com.ruoyi.common.enums;

/**
 * Current limiting type
 *
 * @author ruoyi
 */

public enum LimitType
{
    /**
     * The default policy restricts all traffic
     */
    DEFAULT,

    /**
     * Rate limit by requester IP address
     */
    IP
}
