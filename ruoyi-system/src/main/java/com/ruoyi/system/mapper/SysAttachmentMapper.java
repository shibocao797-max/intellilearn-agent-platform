package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SysAttachment;

/**
 * Attachment management Data layer
 *
 * @author edu-agent
 */
public interface SysAttachmentMapper
{
    /**
     * Query attachment information
     */
    public SysAttachment selectAttachmentById(Long id);

    /**
     * Query an attachment owned by the specified user.
     */
    public SysAttachment selectAttachmentByPathAndOwner(String filePath, String createBy);

    /**
     * Query attachment list
     */
    public List<SysAttachment> selectAttachmentList(SysAttachment attachment);

    /**
     * Add new attachment
     */
    public int insertAttachment(SysAttachment attachment);

    /**
     * Delete attachments in batches
     */
    public int deleteAttachmentByIds(Long[] ids);

    /**
     * Delete attachment metadata for rolled-back file paths.
     */
    public int deleteAttachmentByPaths(String[] filePaths);
}
