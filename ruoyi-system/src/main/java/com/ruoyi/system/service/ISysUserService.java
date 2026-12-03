package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysUser;

/**
 * User Business layer
 *
 * @author ruoyi
 */
public interface ISysUserService
{
    /**
     * Query user list by paging according to conditions
     *
     * @param user User information
     * @return User information collection information
     */
    public List<SysUser> selectUserList(SysUser user);

    /**
     * Paging query of assigned users based on conditions Role list
     *
     * @param user User information
     * @return User information collection information
     */
    public List<SysUser> selectAllocatedList(SysUser user);

    /**
     * Paging query for unassigned users based on conditions Role list
     *
     * @param user User information
     * @return User information collection information
     */
    public List<SysUser> selectUnallocatedList(SysUser user);

    /**
     * Query users by username
     *
     * @param userName Username
     * @return User object information
     */
    public SysUser selectUserByUserName(String userName);

    /**
     * By user ID Query users
     *
     * @param userId User ID
     * @return User object information
     */
    public SysUser selectUserById(Long userId);

    /**
     * by user ID Query user affiliation Role group
     *
     * @param userName Username
     * @return Results
     */
    public String selectUserRoleGroup(String userName);

    /**
     * by user ID Query the position group to which the user belongs
     *
     * @param userName Username
     * @return Results
     */
    public String selectUserPostGroup(String userName);

    /**
     * Verify whether the user name is unique
     *
     * @param user User information
     * @return Results
     */
    public boolean checkUserNameUnique(SysUser user);

    /**
     * Verify whether the mobile phone number is unique
     *
     * @param user User information
     * @return Results
     */
    public boolean checkPhoneUnique(SysUser user);

    /**
     * Verification email Is it unique?
     *
     * @param user User information
     * @return Results
     */
    public boolean checkEmailUnique(SysUser user);

    /**
     * Verify whether the user allows the operation
     *
     * @param user User information
     */
    public void checkUserAllowed(SysUser user);

    /**
     * Verify whether the user has data permissions
     *
     * @param userId User id
     */
    public void checkUserDataScope(Long userId);

    /**
     * Add user information
     *
     * @param user User information
     * @return Results
     */
    public int insertUser(SysUser user);

    /**
     * Registered user information
     *
     * @param user User information
     * @return Results
     */
    public boolean registerUser(SysUser user);

    /**
     * Modify user information
     *
     * @param user User information
     * @return Results
     */
    public int updateUser(SysUser user);

    /**
     * User authorization Role
     *
     * @param userId User ID
     * @param roleIds Role group
     */
    public void insertUserAuth(Long userId, Long[] roleIds);

    /**
     * Modify user status
     *
     * @param user User information
     * @return Results
     */
    public int updateUserStatus(SysUser user);

    /**
     * Modify basic user information
     *
     * @param user User information
     * @return Results
     */
    public int updateUserProfile(SysUser user);

    /**
     * Modify user avatar
     *
     * @param userId User ID
     * @param avatar Avatar address
     * @return Results
     */
    public boolean updateUserAvatar(Long userId, String avatar);

    /**
     * Update user login information (IP and login time)
     *
     * @param userId User ID
     * @param loginIp Login IP Address
     * @param loginDate Login time
     * @return Results
     */
    public void updateLoginInfo(Long userId, String loginIp, Date loginDate);

    /**
     * Reset user password
     *
     * @param user User information
     * @return Results
     */
    public int resetPwd(SysUser user);

    /**
     * Reset user password
     *
     * @param userId User ID
     * @param password Password
     * @return Results
     */
    public int resetUserPwd(Long userId, String password);

    /**
     * By user ID Delete user
     *
     * @param userId User ID
     * @return Results
     */
    public int deleteUserById(Long userId);

    /**
     * Delete user information in batches
     *
     * @param userIds Users who need to be deleted ID
     * @return Results
     */
    public int deleteUserByIds(Long[] userIds);

    /**
     * Import user data
     *
     * @param userList User data list
     * @param isUpdateSupport Whether to update support, if already exists, then update the data
     * @param operName Operation user
     * @return Results
     */
    public String importUser(List<SysUser> userList, Boolean isUpdateSupport, String operName);
}
