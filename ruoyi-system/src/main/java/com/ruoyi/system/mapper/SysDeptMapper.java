package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.common.core.domain.entity.SysDept;

/**
 * Department Management Data layer
 *
 * @author ruoyi
 */
public interface SysDeptMapper
{
    /**
     * Query department management data
     *
     * @param dept Department information
     * @return Department information collection
     */
    public List<SysDept> selectDeptList(SysDept dept);

    /**
     * According to RoleID Query department tree information
     *
     * @param roleId RoleID
     * @param deptCheckStrictly Whether department tree selection items are displayed in association
     * @return Select department list
     */
    public List<Long> selectDeptListByRoleId(@Param("roleId") Long roleId, @Param("deptCheckStrictly") boolean deptCheckStrictly);

    /**
     * According to department ID Query information
     *
     * @param deptId Department ID
     * @return Department information
     */
    public SysDept selectDeptById(Long deptId);

    /**
     * According to ID Query all sub-departments
     *
     * @param deptId Department ID
     * @return Department list
     */
    public List<SysDept> selectChildrenDeptById(Long deptId);

    /**
     * According to ID Query all sub-departments (Normal state)
     *
     * @param deptId Department ID
     * @return Number of sub-departments
     */
    public int selectNormalChildrenDeptById(Long deptId);

    /**
     * Whether there are child nodes
     *
     * @param deptId Department ID
     * @return Results
     */
    public int hasChildByDeptId(Long deptId);

    /**
     * Query whether there are users in the department
     *
     * @param deptId Department ID
     * @return Results
     */
    public int checkDeptExistUser(Long deptId);

    /**
     * Verify whether the department name is unique
     *
     * @param deptName Department name
     * @param parentId Parent Department ID
     * @return Results
     */
    public SysDept checkDeptNameUnique(@Param("deptName") String deptName, @Param("parentId") Long parentId);

    /**
     * Add department information
     *
     * @param dept Department information
     * @return Results
     */
    public int insertDept(SysDept dept);

    /**
     * Modify department information
     *
     * @param dept Department information
     * @return Results
     */
    public int updateDept(SysDept dept);

    /**
     * Modify the normal status of the department
     *
     * @param deptIds Department ID group
     */
    public void updateDeptStatusNormal(Long[] deptIds);

    /**
     * Modify child element relationship
     *
     * @param depts child elements
     * @return Results
     */
    public int updateDeptChildren(@Param("depts") List<SysDept> depts);

    /**
     * Save department sorting
     *
     * @param dept Department information
     */
    public void updateDeptSort(SysDept dept);

    /**
     * Delete department management information
     *
     * @param deptId Department ID
     * @return Results
     */
    public int deleteDeptById(Long deptId);
}
