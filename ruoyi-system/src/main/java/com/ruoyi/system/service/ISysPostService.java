package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.SysPost;

/**
 * Position information Service layer
 *
 * @author ruoyi
 */
public interface ISysPostService
{
    /**
     * Query position information collection
     *
     * @param post Position information
     * @return Position list
     */
    public List<SysPost> selectPostList(SysPost post);

    /**
     * Query all positions
     *
     * @return Position list
     */
    public List<SysPost> selectPostAll();

    /**
     * via post ID Query job information
     *
     * @param postId Position ID
     * @return Role Object information
     */
    public SysPost selectPostById(Long postId);

    /**
     * by user ID Get the position selection box list
     *
     * @param userId User ID
     * @return Select position ID list
     */
    public List<Long> selectPostListByUserId(Long userId);

    /**
     * Verification position name
     *
     * @param post Position information
     * @return Results
     */
    public boolean checkPostNameUnique(SysPost post);

    /**
     * Verify position code
     *
     * @param post Position information
     * @return Results
     */
    public boolean checkPostCodeUnique(SysPost post);

    /**
     * via post ID Query the number of positions used
     *
     * @param postId Position ID
     * @return Results
     */
    public int countUserPostById(Long postId);

    /**
     * Delete position information
     *
     * @param postId Position ID
     * @return Results
     */
    public int deletePostById(Long postId);

    /**
     * Delete position information in batches
     *
     * @param postIds Positions that need to be deleted ID
     * @return Results
     */
    public int deletePostByIds(Long[] postIds);

    /**
     * Added saved position information
     *
     * @param post Position information
     * @return Results
     */
    public int insertPost(SysPost post);

    /**
     * Modify and save position information
     *
     * @param post Position information
     * @return Results
     */
    public int updatePost(SysPost post);
}
