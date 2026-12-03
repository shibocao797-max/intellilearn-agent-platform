package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.entity.SysDept;

/**
 * Department Management Service layer
 *
 * @author ruoyi
 */
public interface ISysDeptService
{
    /**
     * Query department management data
     *
     * @param dept Department information
     * @return Department information collection
     */
    public List<SysDept> selectDeptList(SysDept dept);

    /**
     * Query department tree structure information
     *
     * @param dept Department information
     * @return Department tree information collection
     */
    public List<TreeSelect> selectDeptTreeList(SysDept dept);

    /**
     * The tree structure required to build the front end
     *
     * @param depts Department list
     * @return Tree structure list
     */
    public List<SysDept> buildDeptTree(List<SysDept> depts);

    /**
     * Build the drop-down tree structure required for the front end
     *
     * @param depts Department list
     * @return Drop-down tree structure list
     */
    public List<TreeSelect> buildDeptTreeSelect(List<SysDept> depts);

    /**
     * According to RoleID Query department tree information
     *
     * @param roleId RoleID
     * @return Select department list
     */
    public List<Long> selectDeptListByRoleId(Long roleId);

    /**
     * According to department ID Query information
     *
     * @param deptId Department ID
     * @return Department information
     */
    public SysDept selectDeptById(Long deptId);

    /**
     * According to ID Query all sub-departments (Normal state)
     *
     * @param deptId Department ID
     * @return Number of sub-departments
     */
    public int selectNormalChildrenDeptById(Long deptId);

    /**
     * Whether there is a department sub-node
     *
     * @param deptId Department ID
     * @return Results
     */
    public boolean hasChildByDeptId(Long deptId);

    /**
     * Query whether there are users in the department
     *
     * @param deptId Department ID
     * @return Results true exists false does not exist
     */
    public boolean checkDeptExistUser(Long deptId);

    /**
     * Verify whether the department name is unique
     *
     * @param dept Department information
     * @return Results
     */
    public boolean checkDeptNameUnique(SysDept dept);

    /**
     * Verify whether the department has data permissions
     *
     * @param deptId Department id
     */
    public void checkDeptDataScope(Long deptId);

    /**
     * Added new department information to save
     *
     * @param dept Department information
     * @return Results
     */
    public int insertDept(SysDept dept);

    /**
     * Modify and save department information
     *
     * @param dept Department information
     * @return Results
     */
    public int updateDept(SysDept dept);

    /**
     * Save department sorting
     *
     * @param deptIds Department ID array
     * @param orderNums Sort array
     */
    public void updateDeptSort(String[] deptIds, String[] orderNums);

    /**
     * Delete department management information
     *
     * @param deptId Department ID
     * @return Results
     */
    public int deleteDeptById(Long deptId);
}
