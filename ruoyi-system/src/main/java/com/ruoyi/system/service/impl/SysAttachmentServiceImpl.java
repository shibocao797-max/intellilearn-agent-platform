package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.file.FileStorageService;
import com.ruoyi.system.domain.SysAttachment;
import com.ruoyi.system.mapper.SysAttachmentMapper;
import com.ruoyi.system.service.ISysAttachmentService;

/**
 * Attachment management Service implementation —— Delete physical files simultaneously when deleting database records
 *
 * @author edu-agent
 */
@Service
public class SysAttachmentServiceImpl implements ISysAttachmentService
{
    @Autowired
    private SysAttachmentMapper attachmentMapper;

    @Autowired
    private FileStorageService fileStorageService;

    @Override
    public SysAttachment selectAttachmentById(Long id)
    {
        return attachmentMapper.selectAttachmentById(id);
    }

    @Override
    public List<SysAttachment> selectAttachmentList(SysAttachment attachment)
    {
        return attachmentMapper.selectAttachmentList(attachment);
    }

    @Override
    public int insertAttachment(SysAttachment attachment)
    {
        return attachmentMapper.insertAttachment(attachment);
    }

    @Override
    public int deleteAttachmentByIds(Long[] ids)
    {
        // First query the file path, Delete physical files
        for (Long id : ids)
        {
            SysAttachment attachment = attachmentMapper.selectAttachmentById(id);
            if (attachment != null)
            {
                fileStorageService.delete(attachment.getFilePath());
            }
        }
        // Then delete database records
        return attachmentMapper.deleteAttachmentByIds(ids);
    }
}
