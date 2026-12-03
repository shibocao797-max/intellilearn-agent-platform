package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.SysUserRole;

/**
 * Users and Role Association table Data layer
 *
 * @author ruoyi
 */
public interface SysUserRoleMapper
{
    /**
     * By user ID Delete user and Role Association
     *
     * @param userId User ID
     * @return Results
     */
    public int deleteUserRoleByUserId(Long userId);

    /**
     * Batch delete users and Role Association
     *
     * @param ids Data to be deleted ID
     * @return Results
     */
    public int deleteUserRole(Long[] ids);

    /**
     * through RoleID Query Role Quantity used
     *
     * @param roleId RoleID
     * @return Results
     */
    public int countUserRoleByRoleId(Long roleId);

    /**
     * Add users in batches Role Information
     *
     * @param userRoleList User Role list
     * @return Results
     */
    public int batchUserRole(List<SysUserRole> userRoleList);

    /**
     * Delete user and Role Related information
     *
     * @param userRole Users and Role Related information
     * @return Results
     */
    public int deleteUserRoleInfo(SysUserRole userRole);

    /**
     * Unauthorize users in batches Role
     *
     * @param roleId RoleID
     * @param userIds User data that needs to be deleted ID
     * @return Results
     */
    public int deleteUserRoleInfos(@Param("roleId") Long roleId, @Param("userIds") Long[] userIds);
}
