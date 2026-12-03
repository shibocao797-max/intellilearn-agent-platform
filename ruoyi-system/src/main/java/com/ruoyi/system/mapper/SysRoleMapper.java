package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.common.core.domain.entity.SysRole;

/**
 * Role table Data layer
 *
 * @author ruoyi
 */
public interface SysRoleMapper
{
    /**
     * Paging query based on conditions Role data
     *
     * @param role Role Information
     * @return Role Data collection information
     */
    public List<SysRole> selectRoleList(SysRole role);

    /**
     * by user ID Query Role
     *
     * @param userId User ID
     * @return Role list
     */
    public List<SysRole> selectRolePermissionByUserId(Long userId);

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
     * by user ID Query Role
     *
     * @param userName Username
     * @return Role list
     */
    public List<SysRole> selectRolesByUserName(String userName);

    /**
     * Verification Role Is the name unique?
     *
     * @param roleName Role Name
     * @return Role Information
     */
    public SysRole checkRoleNameUnique(String roleName);

    /**
     * Verification Role Is the permission unique?
     *
     * @param roleKey Role Permissions
     * @return Role Information
     */
    public SysRole checkRoleKeyUnique(String roleKey);

    /**
     * Modify Role Information
     *
     * @param role Role Information
     * @return Results
     */
    public int updateRole(SysRole role);

    /**
     * New Role Information
     *
     * @param role Role Information
     * @return Results
     */
    public int insertRole(SysRole role);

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
}
