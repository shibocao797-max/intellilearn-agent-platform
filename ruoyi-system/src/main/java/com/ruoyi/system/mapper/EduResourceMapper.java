package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.EduResource;

/**
 * Educational resource table Data layer
 *
 * @author ruoyi
 */
public interface EduResourceMapper
{
    /**
     * Query resource details
     *
     * @param id Resources ID
     * @return Resource information
     */
    public EduResource selectResourceById(Long id);

    /**
     * Query the resources owned by the current user, For client details, Play and delete operations use.
     */
    public EduResource selectResourceByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * Query Resource list
     *
     * @param resource Resource information
     * @return Resource collection
     */
    public List<EduResource> selectResourceList(EduResource resource);

    /**
     * Add new resources
     *
     * @param resource Resource information
     * @return Results
     */
    public int insertResource(EduResource resource);

    /**
     * Update resource status
     *
     * @param resource Resource information (id/status/updateBy Required)
     * @return Results
     */
    public int updateResourceStatus(EduResource resource);

    /**
     * Update media resource results
     *
     * @param resource Resource information
     * @return Results
     */
    public int updateMediaResource(EduResource resource);

    /** Updates a video only while it still belongs to the specified user. */
    public int updateOwnedMediaResource(EduResource resource);

    /**
     * Only delete resources belonging to the current user, Do not use an unscoped ID Deletion beyond authority.
     */
    public int deleteResourceByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
