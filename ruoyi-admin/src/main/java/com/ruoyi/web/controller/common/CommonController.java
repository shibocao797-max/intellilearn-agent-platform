package com.ruoyi.web.controller.common;

import java.util.ArrayList;
import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.FileStorageService;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.framework.config.ServerConfig;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.SysAttachment;
import com.ruoyi.system.mapper.SysAttachmentMapper;

/**
 * Generic request handling
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/common")
public class CommonController
{
    private static final Logger log = LoggerFactory.getLogger(CommonController.class);
    private static final int MAX_BATCH_UPLOAD_FILES = 10;

    @Autowired
    private ServerConfig serverConfig;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired(required = false)
    private SysAttachmentMapper attachmentMapper;

    private static final String FILE_DELIMITER = ",";

    /**
     * Universal download request
     * 
     * @param fileName File name
     * @param delete Whether to delete
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/download")
    public void fileDownload(String fileName, Boolean delete, HttpServletResponse response, HttpServletRequest request)
    {
        try
        {
            assertDownloadAuthorized(fileName, Boolean.TRUE.equals(delete));
            if (!FileUtils.checkAllowDownload(fileName))
            {
                throw new Exception(StringUtils.format("Invalid file name ({}); download is not permitted.", fileName));
            }
            String realFileName = System.currentTimeMillis() + fileName.substring(fileName.indexOf("_") + 1);
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, realFileName);
            // Download via FileStorageService (local / MinIO automatic switching)
            fileStorageService.download(fileName, response);
            if (Boolean.TRUE.equals(delete))
            {
                fileStorageService.delete(fileName);
            }
        }
        catch (Exception e)
        {
            log.error("Failed to download file", e);
        }
    }

    /**
     * Universal upload request (single)
     */
    @RateLimiter(time = 60, count = 20, limitType = LimitType.IP)
    @PostMapping("/upload")
    public AjaxResult uploadFile(MultipartFile file) throws Exception
    {
        String validationError = validateUpload(file);
        if (validationError != null)
        {
            return AjaxResult.error(validationError);
        }
        try
        {
            // Upload via FileStorageService (local / MinIO automatic switching)
            String fileName = fileStorageService.upload(RuoYiConfig.getUploadPath(), file, MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION);
            try
            {
                recordAttachment(file, fileName, "COMMON_UPLOAD", null);
                // MinIO returns the complete HTTP URL, and locally returns the relative path of /profile/...
                String url = fileName.startsWith("http") ? fileName : serverConfig.getUrl() + fileName;
                AjaxResult ajax = AjaxResult.success();
                ajax.put("url", url);
                ajax.put("fileName", fileName);
                ajax.put("newFileName", FileUtils.getName(fileName));
                ajax.put("originalFilename", file.getOriginalFilename());
                return ajax;
            }
            catch (Exception metadataError)
            {
                cleanupUploadedFiles(List.of(fileName));
                throw metadataError;
            }
        }
        catch (Exception e)
        {
            log.error("Failed to upload file", e);
            return AjaxResult.error("File upload failed. Please try again later");
        }
    }

    /**
     * Universal upload request (multiple)
     */
    @RateLimiter(time = 60, count = 5, limitType = LimitType.IP)
    @PostMapping("/uploads")
    public AjaxResult uploadFiles(List<MultipartFile> files) throws Exception
    {
        if (files == null || files.isEmpty())
        {
            return AjaxResult.error("Select files to upload");
        }
        if (files.size() > MAX_BATCH_UPLOAD_FILES)
        {
            return AjaxResult.error("Batch uploads support at most " + MAX_BATCH_UPLOAD_FILES + " files");
        }
        for (MultipartFile file : files)
        {
            String validationError = validateUpload(file);
            if (validationError != null)
            {
                return AjaxResult.error(validationError);
            }
        }

        List<String> fileNames = new ArrayList<String>();
        try
        {
            // Upload file path
            String filePath = RuoYiConfig.getUploadPath();
            List<String> urls = new ArrayList<String>();
            List<String> newFileNames = new ArrayList<String>();
            List<String> originalFilenames = new ArrayList<String>();
            for (MultipartFile file : files)
            {
                // Upload via FileStorageService
                String fileName = fileStorageService.upload(filePath, file, MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION);
                fileNames.add(fileName);
                recordAttachment(file, fileName, "COMMON_UPLOAD", null);
                // MinIO returns the complete HTTP URL, and locally returns the relative path of /profile/...
                String url = fileName.startsWith("http") ? fileName : serverConfig.getUrl() + fileName;
                urls.add(url);
                newFileNames.add(FileUtils.getName(fileName));
                originalFilenames.add(file.getOriginalFilename());
            }
            AjaxResult ajax = AjaxResult.success();
            ajax.put("urls", StringUtils.join(urls, FILE_DELIMITER));
            ajax.put("fileNames", StringUtils.join(fileNames, FILE_DELIMITER));
            ajax.put("newFileNames", StringUtils.join(newFileNames, FILE_DELIMITER));
            ajax.put("originalFilenames", StringUtils.join(originalFilenames, FILE_DELIMITER));
            return ajax;
        }
        catch (Exception e)
        {
            cleanupUploadedFiles(fileNames);
            log.error("Failed to upload batch of files", e);
            return AjaxResult.error("File upload failed. Please try again later");
        }
    }

    private String validateUpload(MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            return "An uploaded file is required";
        }
        if (file.getSize() > FileUploadUtils.DEFAULT_MAX_SIZE)
        {
            long maxSizeMb = FileUploadUtils.DEFAULT_MAX_SIZE / 1024 / 1024;
            return StringUtils.format("Each file must not exceed {} MB", maxSizeMb);
        }
        return null;
    }

    private void cleanupUploadedFiles(List<String> fileNames)
    {
        for (String fileName : fileNames)
        {
            try
            {
                if (!fileStorageService.delete(fileName))
                {
                    log.warn("Failed to clean up a file from an incomplete batch upload");
                }
            }
            catch (Exception cleanupError)
            {
                log.warn("Failed to clean up a file from an incomplete batch upload", cleanupError);
            }
        }
        if (attachmentMapper != null && !fileNames.isEmpty())
        {
            try
            {
                attachmentMapper.deleteAttachmentByPaths(fileNames.toArray(new String[0]));
            }
            catch (Exception metadataCleanupError)
            {
                log.warn("Failed to clean up attachment metadata from an incomplete upload", metadataCleanupError);
            }
        }
    }

    /**
     * Universal download of local resources
     */
    @GetMapping("/download/resource")
    @PreAuthorize("isAuthenticated()")
    public void resourceDownload(String resource, HttpServletRequest request, HttpServletResponse response)
            throws Exception
    {
        try
        {
            assertDownloadAuthorized(resource, false);
            if (!FileUtils.checkAllowDownload(resource))
            {
                throw new Exception(StringUtils.format("Invalid resource file ({}); download is not permitted.", resource));
            }
            // Download name
            String downloadName = StringUtils.substringAfterLast(resource, "/");
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, downloadName);
            // Download via FileStorageService (local / MinIO automatic switching)
            fileStorageService.download(resource, response);
        }
        catch (Exception e)
        {
            log.error("Failed to download file", e);
        }
    }

    private void assertDownloadAuthorized(String filePath, boolean delete)
    {
        if (SecurityUtils.isAdmin())
        {
            return;
        }
        if (delete)
        {
            throw new org.springframework.security.access.AccessDeniedException("File deletion requires administrator permission");
        }
        if (attachmentMapper == null)
        {
            throw new org.springframework.security.access.AccessDeniedException("File ownership metadata is unavailable");
        }
        String username = SecurityUtils.getUsername();
        if (attachmentMapper.selectAttachmentByPathAndOwner(filePath, username) == null)
        {
            throw new org.springframework.security.access.AccessDeniedException("File is not owned by current user");
        }
    }

    private void recordAttachment(MultipartFile file, String filePath, String entityType, Long entityId)
    {
        if (attachmentMapper == null)
        {
            log.warn("Attachment metadata mapper is unavailable; file ownership was not recorded");
            return;
        }
        SysAttachment attachment = new SysAttachment();
        attachment.setFileName(file.getOriginalFilename());
        attachment.setFilePath(filePath);
        attachment.setFileSize(file.getSize());
        attachment.setMimeType(file.getContentType());
        attachment.setExtension(FileUploadUtils.getExtension(file));
        attachment.setEntityType(entityType);
        attachment.setEntityId(entityId);
        attachment.setCreateBy(SecurityUtils.getUsername());
        if (attachmentMapper.insertAttachment(attachment) != 1)
        {
            throw new IllegalStateException("Attachment metadata was not persisted");
        }
    }

    /**
     * Generic file deletion request
     */
    @PreAuthorize("@ss.hasPermi('system:attachment:list')")
    @DeleteMapping("/file")
    public AjaxResult fileDelete(String fileName)
    {
        try
        {
            if (!FileUtils.checkAllowDownload(fileName))
            {
                return AjaxResult.error(StringUtils.format("Invalid file name ({}); deletion is not permitted.", fileName));
            }
            boolean deleted = fileStorageService.delete(fileName);
            if (deleted)
            {
                if (attachmentMapper != null)
                {
                    attachmentMapper.deleteAttachmentByPaths(new String[] { fileName });
                }
                return AjaxResult.success();
            }
            return AjaxResult.error("Failed to delete file");
        }
        catch (Exception e)
        {
            log.error("Failed to delete file", e);
            return AjaxResult.error("File deletion failed. Please try again later");
        }
    }
}
