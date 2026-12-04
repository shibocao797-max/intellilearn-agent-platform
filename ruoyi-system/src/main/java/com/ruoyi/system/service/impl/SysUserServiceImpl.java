package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.constant.UserType;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.core.redis.SecurityMutationFence;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.bean.BeanValidators;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.domain.SysPost;
import com.ruoyi.system.domain.SysUserPost;
import com.ruoyi.system.domain.SysUserRole;
import com.ruoyi.system.mapper.SysPostMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.SysUserPostMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysUserService;

/**
 * User Business service implementation
 *
 * @author ruoyi
 */
@Service
public class SysUserServiceImpl implements ISysUserService
{
    private static final Logger log = LoggerFactory.getLogger(SysUserServiceImpl.class);

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SecurityMutationFence securityMutationFence;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysPostMapper postMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private SysUserPostMapper userPostMapper;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ISysDeptService deptService;

    @Autowired
    protected Validator validator;

    /**
     * Query user list by paging according to conditions
     *
     * @param user User information
     * @return User information collection information
     */
    @Override
    @DataScope(deptAlias = "d", userAlias = "u")
    public List<SysUser> selectUserList(SysUser user)
    {
        return userMapper.selectUserList(user);
    }

    /**
     * Paging query of assigned users based on conditions Role list
     *
     * @param user User information
     * @return User information collection information
     */
    @Override
    @DataScope(deptAlias = "d", userAlias = "u")
    public List<SysUser> selectAllocatedList(SysUser user)
    {
        return userMapper.selectAllocatedList(user);
    }

    /**
     * Paging query for unassigned users based on conditions Role list
     *
     * @param user User information
     * @return User information collection information
     */
    @Override
    @DataScope(deptAlias = "d", userAlias = "u")
    public List<SysUser> selectUnallocatedList(SysUser user)
    {
        return userMapper.selectUnallocatedList(user);
    }

    /**
     * Query users by username
     *
     * @param userName Username
     * @return User object information
     */
    @Override
    public SysUser selectUserByUserName(String userName)
    {
        return userMapper.selectUserByUserName(userName);
    }

    /**
     * By user ID Query users
     *
     * @param userId User ID
     * @return User object information
     */
    @Override
    public SysUser selectUserById(Long userId)
    {
        return userMapper.selectUserById(userId);
    }

    /**
     * Query user affiliation Role group
     *
     * @param userName Username
     * @return Results
     */
    @Override
    public String selectUserRoleGroup(String userName)
    {
        List<SysRole> list = roleMapper.selectRolesByUserName(userName);
        if (CollectionUtils.isEmpty(list))
        {
            return StringUtils.EMPTY;
        }
        return list.stream().map(SysRole::getRoleName).collect(Collectors.joining(","));
    }

    /**
     * Query the position group to which the user belongs
     *
     * @param userName Username
     * @return Results
     */
    @Override
    public String selectUserPostGroup(String userName)
    {
        List<SysPost> list = postMapper.selectPostsByUserName(userName);
        if (CollectionUtils.isEmpty(list))
        {
            return StringUtils.EMPTY;
        }
        return list.stream().map(SysPost::getPostName).collect(Collectors.joining(","));
    }

    /**
     * Verify whether the user name is unique
     *
     * @param user User information
     * @return Results
     */
    @Override
    public boolean checkUserNameUnique(SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkUserNameUnique(user.getUserName());
        if (StringUtils.isNotNull(info) && info.getUserId().longValue() != userId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * Verify whether the mobile phone number is unique
     *
     * @param user User information
     * @return
     */
    @Override
    public boolean checkPhoneUnique(SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkPhoneUnique(user.getPhonenumber());
        if (StringUtils.isNotNull(info) && info.getUserId().longValue() != userId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * Verification email Is it unique?
     *
     * @param user User information
     * @return
     */
    @Override
    public boolean checkEmailUnique(SysUser user)
    {
        Long userId = StringUtils.isNull(user.getUserId()) ? -1L : user.getUserId();
        SysUser info = userMapper.checkEmailUnique(user.getEmail());
        if (StringUtils.isNotNull(info) && info.getUserId().longValue() != userId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * Verify whether the user allows the operation
     *
     * @param user User information
     */
    @Override
    public void checkUserAllowed(SysUser user)
    {
        if (StringUtils.isNotNull(user.getUserId()) && user.isAdmin())
        {
            throw new ServiceException("Modifying the super-administrator user is not allowed");
        }
    }

    /**
     * Verify whether the user has data permissions
     *
     * @param userId User id
     */
    @Override
    public void checkUserDataScope(Long userId)
    {
        if (!SecurityUtils.isAdmin())
        {
            SysUser user = new SysUser();
            user.setUserId(userId);
            List<SysUser> users = SpringUtils.getAopProxy(this).selectUserList(user);
            if (StringUtils.isEmpty(users))
            {
                throw new ServiceException("You do not have permission to access user data");
            }
        }
    }

    /**
     * Added saving user information
     *
     * @param user User information
     * @return Results
     */
    @Override
    @Transactional
    public int insertUser(SysUser user)
    {
        // Add user information
        // If no user is specified Type, Default for ordinary users
        if (StringUtils.isEmpty(user.getUserType())) {
            user.setUserType(UserType.USER);
        }
        int rows = userMapper.insertUser(user);
        // Add user position association
        insertUserPost(user);
        // New users and Role Management
        insertUserRole(user);
        return rows;
    }

    /**
     * Registered user information
     *
     * @param user User information
     * @return Results
     */
    @Override
    public boolean registerUser(SysUser user)
    {
        return userMapper.insertUser(user) > 0;
    }

    /**
     * Modify and save user information
     *
     * @param user User information
     * @return Results
     */
    @Override
    @Transactional
    public int updateUser(SysUser user)
    {
        try (var mutation = securityMutationFence.beginUserMutation(user.getUserId()))
        {
            Long userId = user.getUserId();
            // Delete user with Role Association
            userRoleMapper.deleteUserRoleByUserId(userId);
            // New users and Role Management
            insertUserRole(user);
            // Delete the association between user and position
            userPostMapper.deleteUserPostByUserId(userId);
            // Add new users and position management
            insertUserPost(user);
            int rows = userMapper.updateUser(user);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * User authorization Role
     *
     * @param userId User ID
     * @param roleIds Role group
     */
    @Override
    @Transactional
    public void insertUserAuth(Long userId, Long[] roleIds)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userId))
        {
            userRoleMapper.deleteUserRoleByUserId(userId);
            insertUserRole(userId, roleIds);
            mutation.markSuccessful();
        }
    }

    /**
     * Modify user status
     *
     * @param user User information
     * @return Results
     */
    @Override
    public int updateUserStatus(SysUser user)
    {
        try (var mutation = securityMutationFence.beginUserMutation(user.getUserId()))
        {
            int rows = userMapper.updateUserStatus(user.getUserId(), user.getStatus());
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Modify basic user information
     *
     * @param user User information
     * @return Results
     */
    @Override
    public int updateUserProfile(SysUser user)
    {
        return userMapper.updateUserProfile(user);
    }

    /**
     * Modify user avatar
     *
     * @param userId User ID
     * @param avatar Avatar address
     * @return Results
     */
    @Override
    public boolean updateUserAvatar(Long userId, String avatar)
    {
        return userMapper.updateUserAvatar(userId, avatar) > 0;
    }

    /**
     * Update user login information (IP and login time)
     *
     * @param userId User ID
     * @param loginIp Login IP Address
     * @param loginDate Login time
     * @return Results
     */
    public void updateLoginInfo(Long userId, String loginIp, Date loginDate)
    {
        userMapper.updateLoginInfo(userId, loginIp, loginDate);
    }

    /**
     * Reset user password
     *
     * @param user User information
     * @return Results
     */
    @Override
    public int resetPwd(SysUser user)
    {
        return resetUserPwd(user.getUserId(), user.getPassword());
    }

    /**
     * Reset user password
     *
     * @param userId User ID
     * @param password Password
     * @return Results
     */
    @Override
    public int resetUserPwd(Long userId, String password)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userId))
        {
            int rows = userMapper.resetUserPwd(userId, password);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Add new user Role Information
     *
     * @param user User object
     */
    public void insertUserRole(SysUser user)
    {
        this.insertUserRole(user.getUserId(), user.getRoleIds());
    }

    /**
     * Add user position information
     *
     * @param user User object
     */
    public void insertUserPost(SysUser user)
    {
        Long[] posts = user.getPostIds();
        if (StringUtils.isNotEmpty(posts))
        {
            // Add new users and position management
            List<SysUserPost> list = new ArrayList<SysUserPost>(posts.length);
            for (Long postId : posts)
            {
                SysUserPost up = new SysUserPost();
                up.setUserId(user.getUserId());
                up.setPostId(postId);
                list.add(up);
            }
            userPostMapper.batchUserPost(list);
        }
    }

    /**
     * Add new user Role Information
     *
     * @param userId User ID
     * @param roleIds Role group
     */
    public void insertUserRole(Long userId, Long[] roleIds)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userId))
        {
            if (StringUtils.isNotEmpty(roleIds))
            {
                // New users and Role Management
                List<SysUserRole> list = new ArrayList<SysUserRole>(roleIds.length);
                for (Long roleId : roleIds)
                {
                    SysUserRole ur = new SysUserRole();
                    ur.setUserId(userId);
                    ur.setRoleId(roleId);
                    list.add(ur);
                }
                userRoleMapper.batchUserRole(list);
            }
            mutation.markSuccessful();
        }
    }

    /**
     * By user ID Delete user
     *
     * @param userId User ID
     * @return Results
     */
    @Override
    @Transactional
    public int deleteUserById(Long userId)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userId))
        {
            // Delete user with Role Association
            userRoleMapper.deleteUserRoleByUserId(userId);
            // Delete user and position tables
            userPostMapper.deleteUserPostByUserId(userId);
            int rows = userMapper.deleteUserById(userId);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Delete user information in batches
     *
     * @param userIds Users who need to be deleted ID
     * @return Results
     */
    @Override
    @Transactional
    public int deleteUserByIds(Long[] userIds)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userIds))
        {
            for (Long userId : userIds)
            {
                checkUserAllowed(new SysUser(userId));
                checkUserDataScope(userId);
            }
            // Delete user with Role Association
            userRoleMapper.deleteUserRole(userIds);
            // Delete the association between user and position
            userPostMapper.deleteUserPost(userIds);
            int rows = userMapper.deleteUserByIds(userIds);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Import user data
     *
     * @param userList User data list
     * @param isUpdateSupport Whether to update support, if already exists, then update the data
     * @param operName Operation user
     * @return Results
     */
    @Override
    public String importUser(List<SysUser> userList, Boolean isUpdateSupport, String operName)
    {
        if (StringUtils.isNull(userList) || userList.size() == 0)
        {
            throw new ServiceException("User import data must not be empty");
        }
        UserImportResult result;
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            result = importUsers(userList, isUpdateSupport, operName);
            mutation.markSuccessful();
        }
        if (result.hasFailures()) throw new ServiceException(result.message());
        return result.message();
    }

    private record UserImportResult(String message, boolean hasFailures) { }

    private UserImportResult importUsers(List<SysUser> userList, Boolean isUpdateSupport, String operName)
    {
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        for (SysUser user : userList)
        {
            try
            {
                // Verify whether this user exists
                SysUser u = userMapper.selectUserByUserName(user.getUserName());
                if (StringUtils.isNull(u))
                {
                    BeanValidators.validateWithException(validator, user);
                    deptService.checkDeptDataScope(user.getDeptId());
                    String password = configService.selectConfigByKey("sys.user.initPassword");
                    user.setPassword(SecurityUtils.encryptPassword(password));
                    user.setCreateBy(operName);
                    try (var rowMutation = securityMutationFence.beginPolicyMutation())
                    {
                        userMapper.insertUser(user);
                        rowMutation.markSuccessful();
                    }
                    successNum++;
                    successMsg.append("<br/>" + successNum + ". Account " + user.getUserName() + " imported successfully");
                }
                else if (isUpdateSupport)
                {
                    BeanValidators.validateWithException(validator, user);
                    checkUserAllowed(u);
                    checkUserDataScope(u.getUserId());
                    deptService.checkDeptDataScope(user.getDeptId());
                    user.setUserId(u.getUserId());
                    user.setDeptId(u.getDeptId());
                    user.setUpdateBy(operName);
                    try (var rowMutation = securityMutationFence.beginPolicyMutation())
                    {
                        userMapper.updateUser(user);
                        rowMutation.markSuccessful();
                    }
                    successNum++;
                    successMsg.append("<br/>" + successNum + ". Account " + user.getUserName() + " updated successfully");
                }
                else
                {
                    failureNum++;
                    failureMsg.append("<br/>" + failureNum + ". Account " + user.getUserName() + " already exists");
                }
            }
            catch (Exception e)
            {
                failureNum++;
                String msg = "<br/>" + failureNum + ". Account " + user.getUserName() + " import failed: ";
                failureMsg.append(msg + e.getMessage());
                log.error(msg, e);
            }
        }
        if (failureNum > 0)
        {
            failureMsg.insert(0, "Import failed. A total of " + failureNum + " records have invalid formats. Errors: ");
            return new UserImportResult(failureMsg.toString(), true);
        }
        else
        {
            successMsg.insert(0, "All data imported successfully. Total: " + successNum + " records. Details: ");
        }
        return new UserImportResult(successMsg.toString(), false);
    }
}
