package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysRoleDept;

/**
 * Role Association table with departments Data layer
 *
 * @author ruoyi
 */
public interface SysRoleDeptMapper
{
    /**
     * through RoleID Delete Role Associated with the department
     *
     * @param roleId RoleID
     * @return Results
     */
    public int deleteRoleDeptByRoleId(Long roleId);

    /**
     * Batch delete Role Department related information
     *
     * @param ids Data to be deleted ID
     * @return Results
     */
    public int deleteRoleDept(Long[] ids);

    /**
     * Query the quantity used by the department
     *
     * @param deptId Department ID
     * @return Results
     */
    public int selectCountRoleDeptByDeptId(Long deptId);

    /**
     * Add in batches Role Department information
     *
     * @param roleDeptList Role Department list
     * @return Results
     */
    public int batchRoleDept(List<SysRoleDept> roleDeptList);
}
