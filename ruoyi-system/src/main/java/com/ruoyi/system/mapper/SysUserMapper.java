package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.common.core.domain.entity.SysUser;

/**
 * User table Data layer
 *
 * @author ruoyi
 */
public interface SysUserMapper
{
    /**
     * Query user list by paging according to conditions
     *
     * @param sysUser User information
     * @return User information collection information
     */
    public List<SysUser> selectUserList(SysUser sysUser);

    /**
     * Query assigned users by page based on conditions Role list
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
     * Add user information
     *
     * @param user User information
     * @return Results
     */
    public int insertUser(SysUser user);

    /**
     * Modify user information
     *
     * @param user User information
     * @return Results
     */
    public int updateUser(SysUser user);

    /** Updates only the fields editable in a user's own profile. */
    public int updateUserProfile(SysUser user);

    /**
     * Modify user avatar
     *
     * @param userId User ID
     * @param avatar Avatar address
     * @return Results
     */
    public int updateUserAvatar(@Param("userId") Long userId, @Param("avatar") String avatar);

    /**
     * Modify user status
     *
     * @param userId User ID
     * @param status Status
     * @return Results
     */
    public int updateUserStatus(@Param("userId") Long userId, @Param("status") String status);

    /**
     * Update user login information (IP and login time)
     *
     * @param userId User ID
     * @param loginIp Login IP Address
     * @param loginDate Login time
     * @return Results
     */
    public int updateLoginInfo(@Param("userId") Long userId, @Param("loginIp") String loginIp, @Param("loginDate") Date loginDate);

    /**
     * Reset user password
     *
     * @param userId User ID
     * @param password Password
     * @return Results
     */
    public int resetUserPwd(@Param("userId") Long userId, @Param("password") String password);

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
     * Verify whether the user name is unique
     *
     * @param userName Username
     * @return Results
     */
    public SysUser checkUserNameUnique(String userName);

    /**
     * Verify whether the mobile phone number is unique
     *
     * @param phonenumber Mobile phone number
     * @return Results
     */
    public SysUser checkPhoneUnique(String phonenumber);

    /**
     * Verification email Is it unique?
     *
     * @param email User email
     * @return Results
     */
    public SysUser checkEmailUnique(String email);
}
