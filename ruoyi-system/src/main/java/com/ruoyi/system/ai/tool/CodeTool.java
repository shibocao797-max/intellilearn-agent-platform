package com.ruoyi.system.ai.tool;

import com.ruoyi.system.domain.EduResource;
import com.ruoyi.system.mapper.EduResourceMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Code storage and validation tool.
 *
 * Code text is persisted directly in edu_resource (type='code')
 * and highlighted on the frontend using highlight.js.
 *
 * @author edu-agent
 */
@Component
public class CodeTool {

    private static final Logger log = LoggerFactory.getLogger(CodeTool.class);

    @Autowired
    private EduResourceMapper eduResourceMapper;

    /**
     * Save a code example to edu_resource.
     *
     * @param title    Code title, such as Python Binary Search
     * @param language Programming language label, such as Python or Java
     * @param code     Complete code text with English comments
     * @param tags     Tags, such as algorithm,binary search
     * @param userId   User ID owning the AI-generated resource
     * @return Resource ID
     */
    public Long saveCodeExample(String title, String language, String code, String tags, Long userId) {
        EduResource res = new EduResource();
        // Include the language in the title for frontend filtering.
        res.setTitle(language != null ? "[" + language + "] " + title : title);
        res.setContent(code);
        res.setType("code");
        res.setSource("internal");
        res.setTag(tags);
        res.setStatus(ResourceTool.STATUS_REVIEWING);
        res.setCreateBy("AI");
        res.setUserId(userId);           // Assign AI-generated resources to the specified user.
        eduResourceMapper.insertResource(res);
        log.info("Code example saved: id={}, title={}, userId={}, lang={}, length={}",
                res.getId(), title, userId, language, code != null ? code.length() : 0);
        return res.getId();
    }
}
