package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.core.redis.SecurityMutationFence;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.domain.SysRoleDept;
import com.ruoyi.system.domain.SysRoleMenu;
import com.ruoyi.system.domain.SysUserRole;
import com.ruoyi.system.mapper.SysRoleDeptMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysRoleMenuMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysRoleService;

/**
 * Role Business service implementation
 *
 * @author ruoyi
 */
@Service
public class SysRoleServiceImpl implements ISysRoleService
{
    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SecurityMutationFence securityMutationFence;

    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private SysRoleDeptMapper roleDeptMapper;

    /**
     * Paging query based on conditions Role data
     *
     * @param role Role Information
     * @return Role Data collection information
     */
    @Override
    @DataScope(deptAlias = "d")
    public List<SysRole> selectRoleList(SysRole role)
    {
        return roleMapper.selectRoleList(role);
    }

    /**
     * by user ID Query Role
     *
     * @param userId User ID
     * @return Role list
     */
    @Override
    public List<SysRole> selectRolesByUserId(Long userId)
    {
        List<SysRole> userRoles = roleMapper.selectRolePermissionByUserId(userId);
        List<SysRole> roles = selectRoleAll();
        for (SysRole role : roles)
        {
            for (SysRole userRole : userRoles)
            {
                if (role.getRoleId().longValue() == userRole.getRoleId().longValue())
                {
                    role.setFlag(true);
                    break;
                }
            }
        }
        return roles;
    }

    /**
     * by user ID Query permissions
     *
     * @param userId User ID
     * @return Permission list
     */
    @Override
    public Set<String> selectRolePermissionByUserId(Long userId)
    {
        List<SysRole> perms = roleMapper.selectRolePermissionByUserId(userId);
        Set<String> permsSet = new HashSet<>();
        for (SysRole perm : perms)
        {
            if (StringUtils.isNotNull(perm))
            {
                permsSet.addAll(Arrays.asList(perm.getRoleKey().trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * Query all Role
     *
     * @return Role list
     */
    @Override
    public List<SysRole> selectRoleAll()
    {
        return SpringUtils.getAopProxy(this).selectRoleList(new SysRole());
    }

    /**
     * by user ID Get Role Select box list
     *
     * @param userId User ID
     * @return selected RoleID list
     */
    @Override
    public List<Long> selectRoleListByUserId(Long userId)
    {
        return roleMapper.selectRoleListByUserId(userId);
    }

    /**
     * through RoleID Query Role
     *
     * @param roleId RoleID
     * @return Role Object information
     */
    @Override
    public SysRole selectRoleById(Long roleId)
    {
        return roleMapper.selectRoleById(roleId);
    }

    /**
     * Verification Role Is the name unique?
     *
     * @param role Role Information
     * @return Results
     */
    @Override
    public boolean checkRoleNameUnique(SysRole role)
    {
        Long roleId = StringUtils.isNull(role.getRoleId()) ? -1L : role.getRoleId();
        SysRole info = roleMapper.checkRoleNameUnique(role.getRoleName());
        if (StringUtils.isNotNull(info) && info.getRoleId().longValue() != roleId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * Verification Role Is the permission unique?
     *
     * @param role Role Information
     * @return Results
     */
    @Override
    public boolean checkRoleKeyUnique(SysRole role)
    {
        Long roleId = StringUtils.isNull(role.getRoleId()) ? -1L : role.getRoleId();
        SysRole info = roleMapper.checkRoleKeyUnique(role.getRoleKey());
        if (StringUtils.isNotNull(info) && info.getRoleId().longValue() != roleId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * Verification Role Whether to allow the operation
     *
     * @param role Role Information
     */
    @Override
    public void checkRoleAllowed(SysRole role)
    {
        if (StringUtils.isNotNull(role.getRoleId()) && role.isAdmin())
        {
            throw new ServiceException("Modifying the super-administrator role is not allowed");
        }
    }

    /**
     * Verification Role Whether there is data permission
     *
     * @param roleIds Roleid
     */
    @Override
    public void checkRoleDataScope(Long... roleIds)
    {
        if (!SecurityUtils.isAdmin())
        {
            for (Long roleId : roleIds)
            {
                SysRole role = new SysRole();
                role.setRoleId(roleId);
                List<SysRole> roles = SpringUtils.getAopProxy(this).selectRoleList(role);
                if (StringUtils.isEmpty(roles))
                {
                    throw new ServiceException("You do not have permission to access role data");
                }
            }
        }
    }

    /**
     * through RoleID Query Role Quantity used
     *
     * @param roleId RoleID
     * @return Results
     */
    @Override
    public int countUserRoleByRoleId(Long roleId)
    {
        return userRoleMapper.countUserRoleByRoleId(roleId);
    }

    /**
     * Add new save Role Information
     *
     * @param role Role Information
     * @return Results
     */
    @Override
    @Transactional
    public int insertRole(SysRole role)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            // New Role Information
            roleMapper.insertRole(role);
            int rows = insertRoleMenu(role);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Modify and save Role Information
     *
     * @param role Role Information
     * @return Results
     */
    @Override
    @Transactional
    public int updateRole(SysRole role)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            // Modify Role Information
            roleMapper.updateRole(role);
            // Delete Role associated with menu
            roleMenuMapper.deleteRoleMenuByRoleId(role.getRoleId());
            int rows = insertRoleMenu(role);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Modify Role Status
     *
     * @param role Role Information
     * @return Results
     */
    @Override
    public int updateRoleStatus(SysRole role)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            int rows = roleMapper.updateRole(role);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Modify data permission information
     *
     * @param role Role Information
     * @return Results
     */
    @Override
    @Transactional
    public int authDataScope(SysRole role)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            // Modify Role Information
            roleMapper.updateRole(role);
            // Delete Role Associated with department
            roleDeptMapper.deleteRoleDeptByRoleId(role.getRoleId());
            // New Role and department information (Data permissions)
            int rows = insertRoleDept(role);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * New Role Menu information
     *
     * @param role Role object
     */
    public int insertRoleMenu(SysRole role)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            int rows = 1;
            // New users and Role Management
            List<SysRoleMenu> list = new ArrayList<SysRoleMenu>();
            for (Long menuId : role.getMenuIds())
            {
                SysRoleMenu rm = new SysRoleMenu();
                rm.setRoleId(role.getRoleId());
                rm.setMenuId(menuId);
                list.add(rm);
            }
            if (list.size() > 0)
            {
                rows = roleMenuMapper.batchRoleMenu(list);
            }
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * New Role Department information (Data permissions)
     *
     * @param role Role object
     */
    public int insertRoleDept(SysRole role)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            int rows = 1;
            // New Role with the department (Data permissions) Management
            List<SysRoleDept> list = new ArrayList<SysRoleDept>();
            for (Long deptId : role.getDeptIds())
            {
                SysRoleDept rd = new SysRoleDept();
                rd.setRoleId(role.getRoleId());
                rd.setDeptId(deptId);
                list.add(rd);
            }
            if (list.size() > 0)
            {
                rows = roleDeptMapper.batchRoleDept(list);
            }
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * through RoleID Delete Role
     *
     * @param roleId RoleID
     * @return Results
     */
    @Override
    @Transactional
    public int deleteRoleById(Long roleId)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            // Delete Role associated with menu
            roleMenuMapper.deleteRoleMenuByRoleId(roleId);
            // Delete Role Associated with department
            roleDeptMapper.deleteRoleDeptByRoleId(roleId);
            int rows = roleMapper.deleteRoleById(roleId);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Batch delete Role Information
     *
     * @param roleIds Need to be deleted RoleID
     * @return Results
     */
    @Override
    @Transactional
    public int deleteRoleByIds(Long[] roleIds)
    {
        try (var mutation = securityMutationFence.beginPolicyMutation())
        {
            for (Long roleId : roleIds)
            {
                checkRoleAllowed(new SysRole(roleId));
                checkRoleDataScope(roleId);
                SysRole role = selectRoleById(roleId);
                if (countUserRoleByRoleId(roleId) > 0)
                {
                    throw new ServiceException(String.format("%1$s is assigned and cannot be deleted", role.getRoleName()));
                }
            }
            // Delete Role associated with menu
            roleMenuMapper.deleteRoleMenu(roleIds);
            // Delete Role Associated with department
            roleDeptMapper.deleteRoleDept(roleIds);
            int rows = roleMapper.deleteRoleByIds(roleIds);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Unauthorize user Role
     *
     * @param userRole Users and Role Related information
     * @return Results
     */
    @Override
    public int deleteAuthUser(SysUserRole userRole)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userRole.getUserId()))
        {
            int rows = userRoleMapper.deleteUserRoleInfo(userRole);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Unauthorize users in batches Role
     *
     * @param roleId RoleID
     * @param userIds User data requiring deauthorization ID
     * @return Results
     */
    @Override
    public int deleteAuthUsers(Long roleId, Long[] userIds)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userIds))
        {
            int rows = userRoleMapper.deleteUserRoleInfos(roleId, userIds);
            mutation.markSuccessful();
            return rows;
        }
    }

    /**
     * Select authorized users in batches Role
     *
     * @param roleId RoleID
     * @param userIds User data requiring authorization ID
     * @return Results
     */
    @Override
    public int insertAuthUsers(Long roleId, Long[] userIds)
    {
        try (var mutation = securityMutationFence.beginUserMutation(userIds))
        {
            // New users and Role Management
            List<SysUserRole> list = new ArrayList<SysUserRole>();
            for (Long userId : userIds)
            {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                list.add(ur);
            }
            int rows = userRoleMapper.batchUserRole(list);
            mutation.markSuccessful();
            return rows;
        }
    }
}
