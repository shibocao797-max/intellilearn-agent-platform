package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysRoleMenu;

/**
 * Role associated table with menu Data layer
 *
 * @author ruoyi
 */
public interface SysRoleMenuMapper
{
    /**
     * Query the number of menus used
     *
     * @param menuId Menu ID
     * @return Results
     */
    public int checkMenuExistRole(Long menuId);

    /**
     * through RoleID Delete Role associated with menu
     *
     * @param roleId RoleID
     * @return Results
     */
    public int deleteRoleMenuByRoleId(Long roleId);

    /**
     * Batch delete Role Menu related information
     *
     * @param ids Data to be deleted ID
     * @return Results
     */
    public int deleteRoleMenu(Long[] ids);

    /**
     * Add in batches Role Menu information
     *
     * @param roleMenuList Role Menu list
     * @return Results
     */
    public int batchRoleMenu(List<SysRoleMenu> roleMenuList);
}
