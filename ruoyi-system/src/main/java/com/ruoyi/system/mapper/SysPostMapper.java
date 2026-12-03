package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysPost;

/**
 * Position information Data layer
 *
 * @author ruoyi
 */
public interface SysPostMapper
{
    /**
     * Query job data collection
     *
     * @param post Position information
     * @return Position data collection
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
     * Query the position group to which the user belongs
     *
     * @param userName Username
     * @return Results
     */
    public List<SysPost> selectPostsByUserName(String userName);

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
     * Modify position information
     *
     * @param post Position information
     * @return Results
     */
    public int updatePost(SysPost post);

    /**
     * Add new position information
     *
     * @param post Position information
     * @return Results
     */
    public int insertPost(SysPost post);

    /**
     * Verification position name
     *
     * @param postName Position name
     * @return Results
     */
    public SysPost checkPostNameUnique(String postName);

    /**
     * Verify position code
     *
     * @param postCode Position code
     * @return Results
     */
    public SysPost checkPostCodeUnique(String postCode);
}
