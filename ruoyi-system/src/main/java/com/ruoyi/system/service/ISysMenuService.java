package com.ruoyi.system.service;

import java.util.List;
import java.util.Set;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.system.domain.vo.RouterVo;

/**
 * Menu Business layer
 *
 * @author ruoyi
 */
public interface ISysMenuService
{
    /**
     * Query system menu list based on user
     *
     * @param userId User ID
     * @return Menu list
     */
    public List<SysMenu> selectMenuList(Long userId);

    /**
     * Query system menu list based on user
     *
     * @param menu Menu information
     * @param userId User ID
     * @return Menu list
     */
    public List<SysMenu> selectMenuList(SysMenu menu, Long userId);

    /**
     * by user ID Query permissions
     *
     * @param userId User ID
     * @return Permission list
     */
    public Set<String> selectMenuPermsByUserId(Long userId);

    /**
     * According to RoleID Query permissions
     *
     * @param roleId RoleID
     * @return Permission list
     */
    public Set<String> selectMenuPermsByRoleId(Long roleId);

    /**
     * by user ID Query menu tree information
     *
     * @param userId User ID
     * @return Menu list
     */
    public List<SysMenu> selectMenuTreeByUserId(Long userId);

    /**
     * According to RoleID Query menu tree information
     *
     * @param roleId RoleID
     * @return Select menu list
     */
    public List<Long> selectMenuListByRoleId(Long roleId);

    /**
     * Build the menu required for front-end routing
     *
     * @param menus Menu list
     * @return Route list
     */
    public List<RouterVo> buildMenus(List<SysMenu> menus);

    /**
     * The tree structure required to build the front end
     *
     * @param menus Menu list
     * @return Tree structure list
     */
    public List<SysMenu> buildMenuTree(List<SysMenu> menus);

    /**
     * Build the drop-down tree structure required for the front end
     *
     * @param menus Menu list
     * @return Drop-down tree structure list
     */
    public List<TreeSelect> buildMenuTreeSelect(List<SysMenu> menus);

    /**
     * According to the menu ID Query information
     *
     * @param menuId Menu ID
     * @return Menu information
     */
    public SysMenu selectMenuById(Long menuId);

    /**
     * Whether there are menu sub-nodes
     *
     * @param menuId Menu ID
     * @return Results true exists false does not exist
     */
    public boolean hasChildByMenuId(Long menuId);

    /**
     * Query whether the menu exists Role
     *
     * @param menuId Menu ID
     * @return Results true exists false does not exist
     */
    public boolean checkMenuExistRole(Long menuId);

    /**
     * Added save menu information
     *
     * @param menu Menu information
     * @return Results
     */
    public int insertMenu(SysMenu menu);

    /**
     * Modify save menu information
     *
     * @param menu Menu information
     * @return Results
     */
    public int updateMenu(SysMenu menu);

    /**
     * Save menu sorting
     *
     * @param menuIds Menu ID
     * @param orderNums Sort ID
     */
    public void updateMenuSort(String[] menuIds, String[] orderNums);

    /**
     * Delete menu management information
     *
     * @param menuId Menu ID
     * @return Results
     */
    public int deleteMenuById(Long menuId);

    /**
     * Verify whether the menu name is unique
     *
     * @param menu Menu information
     * @return Results
     */
    public boolean checkMenuNameUnique(SysMenu menu);

    /**
     * Verify whether the routing combination is unique
     *
     * @param menu Menu information
     * @return Results
     */
    public boolean checkRouteConfigUnique(SysMenu menu);
}
