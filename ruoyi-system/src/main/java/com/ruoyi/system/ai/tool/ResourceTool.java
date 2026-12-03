package com.ruoyi.system.ai.tool;

import com.ruoyi.common.utils.file.FileStorageService;
import com.ruoyi.system.ai.support.UserFacingTextSanitizer;
import com.ruoyi.system.domain.EduResource;
import com.ruoyi.system.mapper.EduResourceMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Resource storage and retrieval tool.
 *
 * saveDocument() persists content to edu_resource;
 * searchResources() uses the existing mapper queries.
 * uploadFile() reuses FileStorageService for local storage or MinIO.
 *
 * @author edu-agent
 */
@Component
public class ResourceTool {

    private static final Logger log = LoggerFactory.getLogger(ResourceTool.class);

    /** Visible published resource */
    public static final String STATUS_ACTIVE = "0";
    /** AI draft awaiting review */
    public static final String STATUS_REVIEWING = "1";
    /** Replaced by a reviewed and corrected version */
    public static final String STATUS_REPLACED = "2";
    /** Review failed with no usable replacement */
    public static final String STATUS_REJECTED = "3";

    @Autowired
    private EduResourceMapper eduResourceMapper;

    @Autowired
    private FileStorageService fileStorageService;

    /**
     * Save a generated document resource to edu_resource.
     *
     * @param title   Resource title
     * @param content Markdown body content
     * @param tags    Comma-separated tags
     * @param userId  User ID owning the AI-generated resource
     * @return Resource ID (auto-increment primary key)
     */
    public Long saveDocument(String title, String content, String tags, Long userId) {
        EduResource res = new EduResource();
        res.setTitle(UserFacingTextSanitizer.sanitize(title));
        res.setContent(UserFacingTextSanitizer.sanitize(content));
        res.setType("article");         // Document type
        res.setSource("internal");      // Generated internally by AI
        res.setTag(UserFacingTextSanitizer.sanitize(tags));
        res.setStatus(STATUS_REVIEWING);
        res.setCreateBy("AI");
        res.setUserId(userId);          // Assign AI-generated resources to the specified user.
        eduResourceMapper.insertResource(res);
        // insertResource uses useGeneratedKeys to populate the ID automatically.
        log.info("Document saved: id={}, title={}, userId={}, length={}", res.getId(), title, userId,
                content != null ? content.length() : 0);
        return res.getId();
    }

    /**
     * Save any resource type to edu_resource (generic method).
     *
     * Agents use this method for consistent persistence; the type field distinguishes resource types.
     *
     * @param title   Resource title
     * @param content Resource content
     * @param type    Resource type: article / mindmap / code / video / image
     * @param tags    Tags
     * @param userId  User ID owning the AI-generated resource
     * @return Resource ID
     */
    public Long saveResource(String title, String content, String type, String tags, Long userId) {
        EduResource res = new EduResource();
        res.setTitle(UserFacingTextSanitizer.sanitize(title));
        res.setContent(UserFacingTextSanitizer.sanitize(content));
        res.setType(type);
        res.setSource("internal");
        res.setTag(UserFacingTextSanitizer.sanitize(tags));
        res.setStatus(STATUS_REVIEWING);
        res.setCreateBy("AI");
        res.setUserId(userId);          // Assign AI-generated resources to the specified user.
        eduResourceMapper.insertResource(res);
        log.info("Resource saved: id={}, title={}, type={}, userId={}", res.getId(), title, type, userId);
        return res.getId();
    }

    /**
     * Save media with source_url and cover_url for direct frontend preview.
     */
    public Long saveMediaResource(String title, String content, String type, String tags,
                                  Long userId, String sourceUrl, String coverUrl, String duration) {
        EduResource res = new EduResource();
        res.setTitle(UserFacingTextSanitizer.sanitize(title));
        res.setContent(UserFacingTextSanitizer.sanitize(content));
        res.setType(type);
        res.setSource("agnes");
        // URLs are protocol data. Sanitizing provider names inside a hostname
        // or path would persist an invalid address and break media previews.
        res.setSourceUrl(UserFacingTextSanitizer.sanitizeMediaUrl(sourceUrl));
        res.setCoverUrl(UserFacingTextSanitizer.sanitizeMediaUrl(coverUrl));
        res.setDuration(duration);
        res.setTag(UserFacingTextSanitizer.sanitize(tags));
        res.setStatus(STATUS_REVIEWING);
        res.setCreateBy("AI");
        res.setUserId(userId);
        eduResourceMapper.insertResource(res);
        log.info("Media resource saved: id={}, title={}, type={}, sourceUrl={}, userId={}",
                res.getId(), title, type, sourceUrl, userId);
        return res.getId();
    }

    /**
     * Retrieve existing resources by tags and difficulty using SQL fuzzy matching.
     *
     * @param tag Tag keywords
     * @return Resource list
     */
    public List<EduResource> searchResources(String tag) {
        if (tag == null || tag.isBlank()) {
            return Collections.emptyList();
        }
        EduResource query = new EduResource();
        query.setTag(tag);
        query.setStatus(STATUS_ACTIVE);
        return eduResourceMapper.selectResourceList(query);
    }

    /**
     * Update AI resource status for review approval, correction replacement, or rejection.
     */
    public boolean updateResourceStatus(String persistedId, String status) {
        Long id = parseResourceId(persistedId);
        if (id == null || status == null || status.isBlank()) {
            return false;
        }
        EduResource resource = new EduResource();
        resource.setId(id);
        resource.setStatus(status);
        resource.setUpdateBy("AI");
        return eduResourceMapper.updateResourceStatus(resource) > 0;
    }

    public void publishResource(String persistedId) {
        updateResourceStatus(persistedId, STATUS_ACTIVE);
    }

    public void markReplaced(String persistedId) {
        updateResourceStatus(persistedId, STATUS_REPLACED);
    }

    public void markRejected(String persistedId) {
        updateResourceStatus(persistedId, STATUS_REJECTED);
    }

    public boolean updateMediaResult(Long resourceId, String content, String sourceUrl, String coverUrl, String status) {
        if (resourceId == null) {
            return false;
        }
        EduResource resource = new EduResource();
        resource.setId(resourceId);
        resource.setContent(UserFacingTextSanitizer.sanitize(content));
        // Keep the upstream media URL unchanged when polling an async result.
        resource.setSourceUrl(UserFacingTextSanitizer.sanitizeMediaUrl(sourceUrl));
        resource.setCoverUrl(UserFacingTextSanitizer.sanitizeMediaUrl(coverUrl));
        resource.setStatus(status);
        resource.setUpdateBy("AI");
        return eduResourceMapper.updateMediaResource(resource) > 0;
    }

    /** Updates the caller's video using a sanitized result with its exact provider-task binding. */
    public boolean updateOwnedVideoResult(Long resourceId, Long userId, String content,
                                          String sourceUrl, String coverUrl, String status) {
        if (resourceId == null || userId == null) {
            return false;
        }
        EduResource resource = new EduResource();
        resource.setId(resourceId);
        resource.setUserId(userId);
        // The controller sanitizes structured display values before restoring the opaque task ID.
        resource.setContent(content);
        resource.setSourceUrl(UserFacingTextSanitizer.sanitizeMediaUrl(sourceUrl));
        resource.setCoverUrl(UserFacingTextSanitizer.sanitizeMediaUrl(coverUrl));
        resource.setStatus(status);
        resource.setUpdateBy("AI");
        return eduResourceMapper.updateOwnedMediaResource(resource) == 1;
    }

    private Long parseResourceId(String persistedId) {
        if (persistedId == null || persistedId.isBlank()) {
            return null;
        }
        int index = persistedId.lastIndexOf(':');
        String raw = index >= 0 ? persistedId.substring(index + 1) : persistedId;
        try {
            return Long.parseLong(raw);
        } catch (Exception e) {
            log.warn("Unable to parse resource ID: persistedId={}", persistedId);
            return null;
        }
    }

    /**
     * Upload an AI-generated file and return its URL.
     */
    public String uploadFile(String fileName, byte[] content, String contentType) {
        log.info("Upload file: fileName={}, size={}, type={}",
                fileName, content != null ? content.length : 0, contentType);
        try {
            String safeFileName = safeFileName(fileName, contentType);
            return fileStorageService.uploadBytes("ai-generated", safeFileName, content, contentType);
        } catch (Exception e) {
            log.error("AI-generated file upload failed: fileName={}, error={}", fileName, e.getMessage(), e);
            return "";
        }
    }

    private String safeFileName(String fileName, String contentType) {
        String name = fileName == null || fileName.isBlank()
                ? "ai-file-" + UUID.randomUUID()
                : fileName.trim().replace("\\", "/");
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
        if (!name.contains(".")) {
            name = name + extensionOf(contentType);
        }
        return System.currentTimeMillis() + "_" + name;
    }

    private String extensionOf(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return ".bin";
        }
        String type = contentType.toLowerCase(Locale.ROOT);
        if (type.contains("png")) return ".png";
        if (type.contains("jpeg") || type.contains("jpg")) return ".jpg";
        if (type.contains("html")) return ".html";
        if (type.contains("json")) return ".json";
        if (type.contains("svg")) return ".svg";
        if (type.contains("text")) return ".txt";
        return ".bin";
    }
}
