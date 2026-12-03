package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.SysAttachment;

/**
 * Attachment management Service layer
 *
 * @author edu-agent
 */
public interface ISysAttachmentService
{
    /**
     * Query attachment information
     */
    public SysAttachment selectAttachmentById(Long id);

    /**
     * Query attachment list
     */
    public List<SysAttachment> selectAttachmentList(SysAttachment attachment);

    /**
     * Add new attachment
     */
    public int insertAttachment(SysAttachment attachment);

    /**
     * Delete attachments in batches (Also delete physical files)
     */
    public int deleteAttachmentByIds(Long[] ids);
}
