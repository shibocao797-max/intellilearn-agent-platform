package com.ruoyi.system.service;

import java.util.List;
import java.util.Set;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.system.domain.SysUserRole;

/**
 * Role Business layer
 *
 * @author ruoyi
 */
public interface ISysRoleService
{
    /**
     * Paging query based on conditions Role data
     *
     * @param role Role Information
     * @return Role Data collection information
     */
    public List<SysRole> selectRoleList(SysRole role);

    /**
     * by user ID Query Role list
     *
     * @param userId User ID
     * @return Role list
     */
    public List<SysRole> selectRolesByUserId(Long userId);

    /**
     * by user ID Query Role Permissions
     *
     * @param userId User ID
     * @return Permission list
     */
    public Set<String> selectRolePermissionByUserId(Long userId);

    /**
     * Query all Role
     *
     * @return Role list
     */
    public List<SysRole> selectRoleAll();

    /**
     * by user ID Get Role Select box list
     *
     * @param userId User ID
     * @return selected RoleID list
     */
    public List<Long> selectRoleListByUserId(Long userId);

    /**
     * through RoleID Query Role
     *
     * @param roleId RoleID
     * @return Role Object information
     */
    public SysRole selectRoleById(Long roleId);

    /**
     * Verification Role Is the name unique?
     *
     * @param role Role Information
     * @return Results
     */
    public boolean checkRoleNameUnique(SysRole role);

    /**
     * Verification Role Is the permission unique?
     *
     * @param role Role Information
     * @return Results
     */
    public boolean checkRoleKeyUnique(SysRole role);

    /**
     * Verification Role Whether to allow the operation
     *
     * @param role Role Information
     */
    public void checkRoleAllowed(SysRole role);

    /**
     * Verification Role Whether there is data permission
     *
     * @param roleIds Roleid
     */
    public void checkRoleDataScope(Long... roleIds);

    /**
     * through RoleID Query Role Quantity used
     *
     * @param roleId RoleID
     * @return Results
     */
    public int countUserRoleByRoleId(Long roleId);

    /**
     * Add new save Role Information
     *
     * @param role Role Information
     * @return Results
     */
    public int insertRole(SysRole role);

    /**
     * Modify and save Role Information
     *
     * @param role Role Information
     * @return Results
     */
    public int updateRole(SysRole role);

    /**
     * Modify Role Status
     *
     * @param role Role Information
     * @return Results
     */
    public int updateRoleStatus(SysRole role);

    /**
     * Modify data permission information
     *
     * @param role Role Information
     * @return Results
     */
    public int authDataScope(SysRole role);

    /**
     * through RoleID Delete Role
     *
     * @param roleId RoleID
     * @return Results
     */
    public int deleteRoleById(Long roleId);

    /**
     * Batch delete Role Information
     *
     * @param roleIds Need to be deleted RoleID
     * @return Results
     */
    public int deleteRoleByIds(Long[] roleIds);

    /**
     * Unauthorize user Role
     *
     * @param userRole Users and Role Related information
     * @return Results
     */
    public int deleteAuthUser(SysUserRole userRole);

    /**
     * Unauthorize users in batches Role
     *
     * @param roleId RoleID
     * @param userIds User data requiring deauthorization ID
     * @return Results
     */
    public int deleteAuthUsers(Long roleId, Long[] userIds);

    /**
     * Select authorized users in batches Role
     *
     * @param roleId RoleID
     * @param userIds User data that needs to be deleted ID
     * @return Results
     */
    public int insertAuthUsers(Long roleId, Long[] userIds);
}
