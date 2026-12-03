package com.ruoyi.web.controller.system;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.EduResource;
import com.ruoyi.system.ai.support.UserFacingTextSanitizer;
import com.ruoyi.system.mapper.EduResourceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.enums.LimitType;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Client AI generates resource Controller
 *
 * @author edu-agent
 */
@RestController
@RequestMapping("/edu/resource")
public class EduResourceController extends BaseController {

    private static final String ANIMATION_CONTENT_SECURITY_POLICY =
            "sandbox allow-scripts; default-src 'none'; script-src 'unsafe-inline'; "
            + "style-src 'unsafe-inline'; img-src data: blob:; media-src data: blob:; "
            + "base-uri 'none'; form-action 'none'";

    @Autowired
    private EduResourceMapper eduResourceMapper;

    /** Learning behavior tracking tool - records user behavior of viewing resources (required=false is compatible with old environments) */
    @Autowired(required = false)
    private com.ruoyi.system.ai.tool.BehaviorTool behaviorTool;

    @Autowired(required = false)
    private com.ruoyi.system.ai.media.AgnesMediaClient agnesMediaClient;

    @Autowired(required = false)
    private com.ruoyi.system.ai.tool.ResourceTool resourceTool;

    // ================================================================
    // Client interface (accessible to logged in users)
    // ================================================================

    /**
     * Only query the currently logged in user's own AI generated resources.
     *
     * @param status Status filter: visible (default, returns all generated resources), all or 0/1/2/3
     */
    @GetMapping("/user/list")
    public TableDataInfo userList(@RequestParam(required = false) String type,
                               @RequestParam(defaultValue = "visible") String status,
                               @RequestParam(defaultValue = "1") Integer pageNum,
                               @RequestParam(defaultValue = "20") Integer pageSize) {
        EduResource query = new EduResource();
        query.setType(type);
        String normalizedStatus = normalizeUserListStatus(status);
        if (normalizedStatus != null) {
            query.setStatus(normalizedStatus);
        }
        // Only the current user's own resources are checked; the review status does not determine whether the resources are displayed.
        query.setUserId(SecurityUtils.getUserId());
        startPage();
        List<EduResource> list = eduResourceMapper.selectResourceList(query);
        list.replaceAll(this::sanitizeResource);
        return getDataTable(list);
    }

    /**
     * Normalized resource list status filtering.
     *
     * <p> null value, {@code visible} or {@code all} indicates no filtering status; the rest only accept 0/1/2/3 agreed in the resource table.
     * Illegal values ​​are processed as all to avoid misjudgment of user resources as empty due to invalid filter values. </p>
     */
    private String normalizeUserListStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toLowerCase(Locale.ROOT);
        if ("all".equals(normalized) || "visible".equals(normalized)) {
            return null;
        }
        return switch (normalized) {
            case "0", "1", "2", "3" -> normalized;
            default -> null;
        };
    }

    /**
     * Client resource details
     */
    @GetMapping("/detail/{id}")
    public AjaxResult detail(@PathVariable Long id) {
        Long currentUserId = SecurityUtils.getUserId();
        EduResource res = eduResourceMapper.selectResourceByIdAndUserId(id, currentUserId);
        if (isHiddenFromUser(res)) {
            res = null;
        }
        if (res != null) {
            // Record the behavior of viewing resources (silent recording, failure does not affect the main process)
            try {
                if (behaviorTool != null) {
                    behaviorTool.logBehavior(currentUserId, "VIEW_RESOURCE",
                            "resource", id, 0);
                }
            } catch (Exception ignore) { /* rowas Recordfaileddoes not block */ }
        }
        return res != null ? success(sanitizeResource(res)) : error("Resource not found");
    }

    /**
     * Delete the currently logged in user's own resources. The deletion condition includes both resource ID and user ID.
     * Neither management-side recommended resources nor other user resources can be deleted through this interface.
     */
    @DeleteMapping("/user/{id}")
    public AjaxResult deleteUserResource(@PathVariable Long id) {
        Long currentUserId = SecurityUtils.getUserId();
        int rows = eduResourceMapper.deleteResourceByIdAndUserId(id, currentUserId);
        if (rows != 1) {
            return error("Resource not found or deletion is not permitted");
        }
        try {
            if (behaviorTool != null) {
                behaviorTool.logBehavior(currentUserId, "DELETE_RESOURCE", "resource", id, 0);
            }
        } catch (Exception ignore) { /* rowas Recordfaileddoes not blockDelete */ }
        return success(Map.of("deleted", id));
    }

    /**
     * Teaching animation resources can be played.
     *
     * The backend directly returns the self-contained HTML generated by AI for playback by iframe or a new window.
     */
    @GetMapping(value = "/animation/{id}/play", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> playAnimation(@PathVariable Long id) {
        Long currentUserId = SecurityUtils.getUserId();
        EduResource res = eduResourceMapper.selectResourceByIdAndUserId(id, currentUserId);
        if (isHiddenFromUser(res)) {
            return animationResponse(404, MediaType.TEXT_PLAIN, "Resource not found or access denied");
        }
        if (!"animation".equals(res.getType()) || res.getContent() == null
                || !res.getContent().toLowerCase(Locale.ROOT).contains("<!doctype html")) {
            return animationResponse(400, MediaType.TEXT_PLAIN, "This resource is not a playable animation");
        }
        return animationResponse(200, MediaType.TEXT_HTML, UserFacingTextSanitizer.sanitize(res.getContent()));
    }

    private ResponseEntity<String> animationResponse(int status, MediaType contentType, String body) {
        return ResponseEntity.status(status)
                .contentType(contentType)
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", ANIMATION_CONTENT_SECURITY_POLICY)
                .header("Cache-Control", "no-store")
                .header("Referrer-Policy", "no-referrer")
                .body(body);
    }

    /**
     * Query the Agnes video asynchronous task status.
     */
    @GetMapping("/video/{videoId}/status")
    @RateLimiter(time = 60, count = 30, limitType = LimitType.IP)
    public AjaxResult videoStatus(@PathVariable String videoId,
                                  @RequestParam Long resourceId,
                                  @RequestParam(defaultValue = "1") Integer attempts,
                                  @RequestParam(defaultValue = "2000") Long intervalMs) {
        if (agnesMediaClient == null) {
            return error("Media service is disabled");
        }
        try {
            Long currentUserId = SecurityUtils.getUserId();
            EduResource ownedResource = resourceId == null ? null
                    : eduResourceMapper.selectResourceByIdAndUserId(resourceId, currentUserId);
            if (isHiddenFromUser(ownedResource)) {
                return error("Resource not found or access denied");
            }
            String boundVideoId = getBoundVideoId(ownedResource);
            if (boundVideoId == null || !boundVideoId.equals(videoId)) {
                return error("Resource not found or access denied");
            }
            int safeAttempts = Math.max(1, Math.min(10, attempts == null ? 1 : attempts));
            long safeIntervalMs = Math.max(0L, Math.min(10000L, intervalMs == null ? 2000L : intervalMs));
            Map<String, Object> status = new LinkedHashMap<>();
            agnesMediaClient.pollVideoStatus(boundVideoId, safeAttempts, safeIntervalMs)
                    .forEach((key, value) -> status.put(key, UserFacingTextSanitizer.sanitizeValue(value)));
            // A provider response cannot remove or replace the validated resource binding.
            status.put("videoId", boundVideoId);
            Object videoUrl = status.get("videoUrl");
            boolean completed = "completed".equals(String.valueOf(status.get("status")));
            boolean failed = "failed".equals(String.valueOf(status.get("status")));
            boolean hasVideoUrl = videoUrl != null && !String.valueOf(videoUrl).isBlank();
            boolean resourceUpdated = false;
            if (resourceTool != null) {
                if (completed && hasVideoUrl) {
                    resourceUpdated = resourceTool.updateOwnedVideoResult(resourceId, currentUserId,
                            JSON.toJSONString(status),
                            String.valueOf(videoUrl),
                            null,
                            com.ruoyi.system.ai.tool.ResourceTool.STATUS_ACTIVE);
                } else if (failed) {
                    resourceUpdated = resourceTool.updateOwnedVideoResult(resourceId, currentUserId,
                            JSON.toJSONString(status),
                            null,
                            null,
                            com.ruoyi.system.ai.tool.ResourceTool.STATUS_REJECTED);
                }
            }
            status.put("resourceUpdated", resourceUpdated);
            return success(status);
        } catch (Exception e) {
            return error("Failed to retrieve video status. Please try again later");
        }
    }

    private String getBoundVideoId(EduResource resource) {
        if (!"video".equals(resource.getType()) || resource.getContent() == null) {
            return null;
        }
        try {
            JSONObject content = JSON.parseObject(resource.getContent());
            Object binding = content == null ? null : content.get("videoId");
            return binding instanceof String id && !id.isBlank() ? id : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private boolean isHiddenFromUser(EduResource resource) {
        return resource == null;
    }

    private EduResource sanitizeResource(EduResource resource) {
        if (resource == null) {
            return null;
        }
        resource.setTitle(UserFacingTextSanitizer.sanitize(resource.getTitle()));
        resource.setDescription(UserFacingTextSanitizer.sanitize(resource.getDescription()));
        resource.setContent(UserFacingTextSanitizer.sanitize(resource.getContent()));
        resource.setTag(UserFacingTextSanitizer.sanitize(resource.getTag()));
        // Keep media URLs byte-for-byte stable. Provider-name redaction must
        // never turn a valid hostname or path into an unusable URL.
        resource.setSourceUrl(UserFacingTextSanitizer.sanitizeMediaUrl(resource.getSourceUrl()));
        resource.setCoverUrl(UserFacingTextSanitizer.sanitizeMediaUrl(resource.getCoverUrl()));
        return resource;
    }
}
