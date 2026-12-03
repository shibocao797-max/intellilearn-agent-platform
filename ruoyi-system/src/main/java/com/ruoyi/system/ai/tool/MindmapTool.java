package com.ruoyi.system.ai.tool;

import com.ruoyi.system.domain.EduResource;
import com.ruoyi.system.mapper.EduResourceMapper;
import net.sourceforge.plantuml.SourceStringReader;
import net.sourceforge.plantuml.security.SecurityUtils;
import net.sourceforge.plantuml.security.SecurityProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * Mind-map tool: server-side PlantUML rendering to PNG images.
 *
 * Previous workflow: LLM outputs Markmap Markdown; the frontend loads markmap.js from a CDN for browser rendering.
 * Current workflow: LLM outputs PlantUML @startmindmap; the server renders PNG, displayed using a frontend img tag.
 *
 * @author edu-agent
 */
@Component
public class MindmapTool {

    private static final Logger log = LoggerFactory.getLogger(MindmapTool.class);
    private static final int MAX_SOURCE_LENGTH = 12000;
    private static final int MAX_NODE_COUNT = 200;
    private static final Pattern MINDMAP_NODE = Pattern.compile("\\*{1,4}\\s+[^\\r\\n]{1,160}");

    static {
        System.setProperty("PLANTUML_SECURITY_PROFILE", "SANDBOX");
    }

    @Autowired
    private EduResourceMapper eduResourceMapper;

    @Autowired
    private ResourceTool resourceTool;

    /**
     * Render LLM-generated PlantUML to PNG and persist it in edu_resource.
     *
     * @param title        Mind-map title, usually the concept name
     * @param plantUmlCode LLM-generated PlantUML source containing @startmindmap...@endmindmap
     * @param userId       User ID owning the AI-generated resource
     * @return Resource ID
     */
    public Long renderAndSave(String title, String plantUmlCode, Long userId) {
        // 1. Extract @startmindmap...@endmindmap from the LLM response, tolerating extra text.
        String extracted;
        try {
            if (SecurityUtils.getSecurityProfile() != SecurityProfile.SANDBOX) {
                throw new IllegalStateException("PlantUML sandbox security profile is not active");
            }
            extracted = validatePlantUml(extractPlantUml(plantUmlCode));
        } catch (RuntimeException e) {
            log.warn("Rejected unsafe or invalid PlantUML input: title={}, userId={}, reason={}",
                    title, userId, e.getMessage());
            return saveResource(title, plantUmlCode, null, "text", userId);
        }

        // 2. Render a PNG image with PlantUML.
        SourceStringReader reader = new SourceStringReader(extracted);
        ByteArrayOutputStream pngStream = new ByteArrayOutputStream();
        try {
            reader.outputImage(pngStream);
        } catch (Exception e) {
            log.error("PlantUML rendering failed: title={}, userId={}", title, userId, e);
            // Fallback: save the raw text for frontend document-mode display.
            return saveResource(title, plantUmlCode, null, "text", userId);
        }

        // 3. Encode as Base64 for direct frontend display using an img data URI.
        String base64Png = "data:image/png;base64," +
                Base64.getEncoder().encodeToString(pngStream.toByteArray());
        String sourceUrl = "";
        try {
            sourceUrl = resourceTool.uploadFile("mindmap-" + userId + ".png", pngStream.toByteArray(), "image/png");
        } catch (Exception e) {
            log.warn("Mind-map PNG upload failed; retaining Base64 display: title={}, error={}", title, e.getMessage());
        }

        log.info("PlantUML Mind-map rendering succeeded: title={}, userId={}, size={}KB",
                title, userId, pngStream.size() / 1024);

        return saveResource(title, base64Png, sourceUrl, "png_base64", userId);
    }

    /**
     * Extract the @startmindmap...@endmindmap block from the LLM response.
     * Tolerate extra explanatory text before and after the desired output.
     */
    private String extractPlantUml(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        int start = raw.indexOf("@startmindmap");
        int end = raw.indexOf("@endmindmap");
        if (start >= 0 && end > start) {
            return raw.substring(start, end + "@endmindmap".length());
        }
        // If markers are missing, try rendering the raw text as a formatting fallback.
        log.warn("No @startmindmap/@endmindmap markers found; using the raw text");
        return raw;
    }

    static String validatePlantUml(String source) {
        if (source == null || source.length() > MAX_SOURCE_LENGTH) {
            throw new IllegalArgumentException("Mind-map source is empty or exceeds the length limit");
        }

        String[] lines = source.strip().split("\\R");
        if (lines.length < 3 || !"@startmindmap".equals(lines[0].trim())
                || !"@endmindmap".equals(lines[lines.length - 1].trim())) {
            throw new IllegalArgumentException("Invalid mind-map format");
        }

        int nodeCount = 0;
        int previousDepth = 0;
        for (int index = 1; index < lines.length - 1; index++) {
            String line = lines[index].trim();
            if (line.isEmpty()) {
                continue;
            }
            if (!MINDMAP_NODE.matcher(line).matches()) {
                throw new IllegalArgumentException("Only mind-map node text is supported; PlantUML directives are not allowed");
            }

            int depth = 0;
            while (depth < line.length() && line.charAt(depth) == '*') {
                depth++;
            }
            if (++nodeCount > MAX_NODE_COUNT || (nodeCount == 1 && depth != 1)
                    || (nodeCount > 1 && (depth == 1 || depth > previousDepth + 1))) {
                throw new IllegalArgumentException("Invalid mind-map node count or hierarchy");
            }
            previousDepth = depth;
        }
        if (nodeCount == 0) {
            throw new IllegalArgumentException("A mind map requires at least one node");
        }
        return String.join("\n", lines);
    }

    /**
     * Save to edu_resource.
     * @param title       Resource title
     * @param content     Resource content (Base64 PNG or PlantUML source)
     * @param contentType Content type: png_base64=Base64 image; text=plain text
     * @param userId      User ID
     */
    private Long saveResource(String title, String content, String sourceUrl, String contentType, Long userId) {
        EduResource res = new EduResource();
        res.setTitle(title);
        res.setContent(content);
        res.setType("mindmap");
        res.setSource("internal");
        if (sourceUrl != null && !sourceUrl.isBlank()) {
            res.setSourceUrl(sourceUrl);
            res.setCoverUrl(sourceUrl);
        }
        res.setTag(contentType);  // Use tag to identify the content type for frontend display.
        res.setStatus(ResourceTool.STATUS_REVIEWING);
        res.setCreateBy("AI");
        res.setUserId(userId);
        eduResourceMapper.insertResource(res);
        return res.getId();
    }
}
