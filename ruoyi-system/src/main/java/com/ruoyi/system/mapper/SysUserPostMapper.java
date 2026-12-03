package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysUserPost;

/**
 * User and position association table Data layer
 *
 * @author ruoyi
 */
public interface SysUserPostMapper
{
    /**
     * By user ID Delete user and position association
     *
     * @param userId User ID
     * @return Results
     */
    public int deleteUserPostByUserId(Long userId);

    /**
     * via post ID Query the number of positions used
     *
     * @param postId Position ID
     * @return Results
     */
    public int countUserPostById(Long postId);

    /**
     * Delete user and position associations in batches
     *
     * @param ids Data to be deleted ID
     * @return Results
     */
    public int deleteUserPost(Long[] ids);

    /**
     * Add user position information in batches
     *
     * @param userPostList User position list
     * @return Results
     */
    public int batchUserPost(List<SysUserPost> userPostList);
}
