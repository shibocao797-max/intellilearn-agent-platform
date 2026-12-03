package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.system.domain.SysUserOnline;

/**
 * Online users Service layer
 *
 * @author ruoyi
 */
public interface ISysUserOnlineService
{
    /**
     * Query information by login address
     *
     * @param ipaddr Login address
     * @param user User information
     * @return Online user information
     */
    public SysUserOnline selectOnlineByIpaddr(String ipaddr, LoginUser user);

    /**
     * Query information by user name
     *
     * @param userName Username
     * @param user User information
     * @return Online user information
     */
    public SysUserOnline selectOnlineByUserName(String userName, LoginUser user);

    /**
     * By login address / User name query information
     *
     * @param ipaddr Login address
     * @param userName Username
     * @param user User information
     * @return Online user information
     */
    public SysUserOnline selectOnlineByInfo(String ipaddr, String userName, LoginUser user);

    /**
     * Set online user information
     *
     * @param user User information
     * @return Online users
     */
    public SysUserOnline loginUserToUserOnline(LoginUser user);
}
