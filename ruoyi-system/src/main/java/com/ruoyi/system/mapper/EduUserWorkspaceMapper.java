package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.EduUserWorkspace;
import org.apache.ibatis.annotations.Param;

/**
 * Workspace persistence mapper.
 */
public interface EduUserWorkspaceMapper
{
    EduUserWorkspace selectByUserId(Long userId);

    int insertWorkspace(EduUserWorkspace workspace);

    int updateWorkspaceByUserId(EduUserWorkspace workspace);

    int updateWorkspaceIfUnchanged(@Param("userId") Long userId,
        @Param("expectedJson") String expectedJson, @Param("workspaceJson") String workspaceJson);
}
