package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.common.core.domain.entity.SysMenu;

/**
 * Menu table Data layer
 *
 * @author ruoyi
 */
public interface SysMenuMapper
{
    /**
     * Query system menu list
     *
     * @param menu Menu information
     * @return Menu list
     */
    public List<SysMenu> selectMenuList(SysMenu menu);

    /**
     * Based on all user permissions
     *
     * @return Permission list
     */
    public List<String> selectMenuPerms();

    /**
     * Query system menu list based on user
     *
     * @param menu Menu information
     * @return Menu list
     */
    public List<SysMenu> selectMenuListByUserId(SysMenu menu);

    /**
     * According to RoleID Query permissions
     *
     * @param roleId RoleID
     * @return Permission list
     */
    public List<String> selectMenuPermsByRoleId(Long roleId);

    /**
     * by user ID Query permissions
     *
     * @param userId User ID
     * @return Permission list
     */
    public List<String> selectMenuPermsByUserId(Long userId);

    /**
     * by user ID Query menu
     *
     * @return Menu list
     */
    public List<SysMenu> selectMenuTreeAll();

    /**
     * by user ID Query menu
     *
     * @param userId User ID
     * @return Menu list
     */
    public List<SysMenu> selectMenuTreeByUserId(Long userId);

    /**
     * According to RoleID Query menu tree information
     *
     * @param roleId RoleID
     * @param menuCheckStrictly Whether the menu tree selection items are displayed in association
     * @return Select menu list
     */
    public List<Long> selectMenuListByRoleId(@Param("roleId") Long roleId, @Param("menuCheckStrictly") boolean menuCheckStrictly);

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
     * @return Results
     */
    public int hasChildByMenuId(Long menuId);

    /**
     * Added menu information
     *
     * @param menu Menu information
     * @return Results
     */
    public int insertMenu(SysMenu menu);

    /**
     * Modify menu information
     *
     * @param menu Menu information
     * @return Results
     */
    public int updateMenu(SysMenu menu);

    /**
     * Save menu sorting
     *
     * @param menu Menu information
     */
    public void updateMenuSort(SysMenu menu);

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
     * @param menuName Menu name
     * @param parentId Parent menu ID
     * @return Results
     */
    public SysMenu checkMenuNameUnique(@Param("menuName") String menuName, @Param("parentId") Long parentId);

    /**
     * Query menu information based on routing path or name (Used for uniqueness verification)
     *
     * @param path routing address
     * @param routeName Route name
     * @return Matching menu list
     */
    public List<SysMenu> selectMenusByPathOrRouteName(@Param("path") String path, @Param("routeName") String routeName);
}
