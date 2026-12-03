package com.ruoyi.system.ai.service;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.exception.WorkspaceException;
import com.ruoyi.system.domain.EduUserWorkspace;
import com.ruoyi.system.mapper.EduUserWorkspaceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Persists user-facing project/session workspace metadata.
 */
@Service
public class UserWorkspaceService
{
    private static final String DEFAULT_PROJECT_NAME = "Default project";
    private static final String UNTITLED_PROJECT_NAME = "Untitled project";
    public static final String DEFAULT_COORDINATOR_NICKNAME = "Coordinator";
    private static final int MAX_COORDINATOR_NICKNAME_CODE_POINTS = 20;
    private static final int MAX_WORKSPACE_BYTES = 1024 * 1024;
    private static final int MAX_PROJECTS = 256;
    private static final int MAX_SESSION_NAMES = 5000;
    private static final int MAX_REFERENCES = 10000;
    private static final int MAX_ID_CODE_POINTS = 128;
    private static final int MAX_NAME_CODE_POINTS = 200;
    private static final Pattern REVISION = Pattern.compile("v1:(?:empty|[0-9a-f]{64})");
    private static final Set<String> WORKSPACE_FIELDS = Set.of("revision", "projects", "sessionNames",
        "activeProjectId", "activeSessionId", "coordinatorNickname");
    private static final Set<String> PROJECT_FIELDS = Set.of("id", "name", "sessionIds", "collapsed", "createdAt");

    @Autowired
    private EduUserWorkspaceMapper workspaceMapper;

    public Map<String, Object> getWorkspace(Long userId)
    {
        EduUserWorkspace workspace = workspaceMapper.selectByUserId(userId);
        String raw = workspace == null ? null : workspace.getWorkspaceJson();
        Object parsed = raw == null || raw.isBlank() ? null : JSON.parse(raw);
        Map<String, Object> result = parsed instanceof Map ? normalizeWorkspace(castMap(parsed)) : emptyWorkspace();
        result.put("revision", workspace == null ? "v1:empty" : revision(raw));
        return result;
    }

    public Map<String, Object> saveWorkspace(Long userId, Map<String, Object> payload)
    {
        String expectedRevision = validateRevision(payload);
        validateAuthoredWorkspace(payload);
        Map<String, Object> normalized = normalizeWorkspace(payload);
        String nextJson = JSON.toJSONString(normalized);
        if (nextJson.getBytes(StandardCharsets.UTF_8).length > MAX_WORKSPACE_BYTES)
        {
            throw invalid("Workspace metadata must not exceed 1 MiB");
        }
        EduUserWorkspace existing = workspaceMapper.selectByUserId(userId);
        String currentRevision = existing == null ? "v1:empty" : revision(existing.getWorkspaceJson());
        if (!expectedRevision.equals(currentRevision)) throw conflict();

        if (existing == null)
        {
            EduUserWorkspace workspace = new EduUserWorkspace();
            workspace.setUserId(userId);
            workspace.setWorkspaceJson(nextJson);
            try
            {
                workspaceMapper.insertWorkspace(workspace);
            }
            catch (DuplicateKeyException race)
            {
                throw conflict();
            }
        }
        else if (!Objects.equals(nextJson, existing.getWorkspaceJson()) &&
            workspaceMapper.updateWorkspaceIfUnchanged(userId, existing.getWorkspaceJson(), nextJson) != 1)
        {
            throw conflict();
        }
        return Map.of("revision", revision(nextJson));
    }

    private String validateRevision(Map<String, Object> payload)
    {
        if (payload == null || !payload.containsKey("revision") || payload.get("revision") == null)
        {
            throw new WorkspaceException(428, "A workspace revision is required. Reload before saving");
        }
        Object value = payload.get("revision");
        if (!(value instanceof String text) || !REVISION.matcher(text).matches())
        {
            throw invalid("The workspace revision is invalid. Reload before saving");
        }
        return (String) value;
    }

    private String revision(String raw)
    {
        try
        {
            return "v1:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest((raw == null ? "" : raw).getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException impossible)
        {
            throw new IllegalStateException("SHA-256 is required", impossible);
        }
    }

    private WorkspaceException conflict()
    {
        return new WorkspaceException(409, "The workspace changed on another device. Review before saving");
    }

    private WorkspaceException invalid(String message)
    {
        return new WorkspaceException(400, message);
    }

    private void validateAuthoredWorkspace(Map<String, Object> payload)
    {
        if (!WORKSPACE_FIELDS.containsAll(payload.keySet())) throw invalid("Unsupported workspace fields");
        int references = 0;
        Object projects = payload.get("projects");
        if (payload.containsKey("projects"))
        {
            if (!(projects instanceof Collection<?> list) || list.size() > MAX_PROJECTS)
                throw invalid("Workspace must contain at most 256 projects");
            Set<String> projectIds = new LinkedHashSet<>();
            for (Object item : list)
            {
                if (!(item instanceof Map<?, ?> project)) throw invalid("Each workspace project must be an object");
                if (!PROJECT_FIELDS.containsAll(project.keySet())) throw invalid("Unsupported project fields");
                String id = validateText(project.get("id"), MAX_ID_CODE_POINTS, false, "Project ID");
                if (!projectIds.add(id)) throw invalid("Project IDs must be unique");
                validateText(project.get("name"), MAX_NAME_CODE_POINTS, false, "Project name");
                if (!(project.get("sessionIds") instanceof Collection<?> sessionIds))
                    throw invalid("Project session IDs must be an array");
                Set<String> unique = new LinkedHashSet<>();
                for (Object sessionId : sessionIds)
                {
                    String value = validateText(sessionId, MAX_ID_CODE_POINTS, false, "Session ID");
                    if (!unique.add(value)) throw invalid("Project session IDs must be unique");
                    if (++references > MAX_REFERENCES) throw invalid("Workspace contains too many session references");
                }
                if (project.containsKey("createdAt")) validateText(project.get("createdAt"), 128, true, "Project creation time");
                if (project.containsKey("collapsed") && !(project.get("collapsed") instanceof Boolean))
                    throw invalid("Project collapsed state must be a boolean");
            }
        }
        Object names = payload.get("sessionNames");
        if (payload.containsKey("sessionNames"))
        {
            if (!(names instanceof Map<?, ?> entries) || entries.size() > MAX_SESSION_NAMES)
                throw invalid("Workspace must contain at most 5000 session names");
            for (Map.Entry<?, ?> entry : entries.entrySet())
            {
                validateText(entry.getKey(), MAX_ID_CODE_POINTS, false, "Session ID");
                validateText(entry.getValue(), MAX_NAME_CODE_POINTS, false, "Session name");
                if (++references > MAX_REFERENCES) throw invalid("Workspace contains too many session references");
            }
        }
        for (String field : List.of("activeProjectId", "activeSessionId"))
            if (payload.containsKey(field)) validateText(payload.get(field), MAX_ID_CODE_POINTS, true, field);
        if (payload.containsKey("coordinatorNickname"))
        {
            Object nickname = payload.get("coordinatorNickname");
            if (nickname != null && !(nickname instanceof String)) throw invalid("Coordinator nickname must be text");
            try { normalizeCoordinatorNickname(nickname); }
            catch (ServiceException error) { throw invalid(error.getMessage()); }
        }
    }

    private String validateText(Object value, int limit, boolean allowEmpty, String field)
    {
        if (!(value instanceof String text) || (!allowEmpty && text.isBlank()) ||
            text.codePointCount(0, text.length()) > limit || text.codePoints().anyMatch(Character::isISOControl) ||
            !text.equals(text.trim()))
        {
            throw invalid(field + " is invalid or exceeds its character limit");
        }
        return (String) value;
    }

    private Map<String, Object> emptyWorkspace()
    {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("projects", new ArrayList<>());
        payload.put("sessionNames", new LinkedHashMap<>());
        payload.put("activeProjectId", "");
        payload.put("activeSessionId", "");
        payload.put("coordinatorNickname", DEFAULT_COORDINATOR_NICKNAME);
        return payload;
    }

    private Map<String, Object> normalizeWorkspace(Map<String, Object> payload)
    {
        Map<String, Object> normalized = emptyWorkspace();
        if (payload == null)
        {
            return normalized;
        }

        normalized.put("projects", normalizeProjects(payload.get("projects")));
        normalized.put("sessionNames", normalizeSessionNames(payload.get("sessionNames")));
        normalized.put("activeProjectId", asString(payload.get("activeProjectId")));
        normalized.put("activeSessionId", asString(payload.get("activeSessionId")));
        normalized.put("coordinatorNickname", normalizeCoordinatorNickname(payload.get("coordinatorNickname")));
        return normalized;
    }

    private String normalizeCoordinatorNickname(Object rawNickname)
    {
        String nickname = rawNickname == null ? "" : String.valueOf(rawNickname).strip();
        if (nickname.isEmpty())
        {
            return DEFAULT_COORDINATOR_NICKNAME;
        }
        if (nickname.codePoints().anyMatch(Character::isISOControl))
        {
            throw new ServiceException("Coordinator nickname must not contain control characters");
        }
        if (nickname.codePointCount(0, nickname.length()) > MAX_COORDINATOR_NICKNAME_CODE_POINTS)
        {
            throw new ServiceException("Coordinator nickname must not exceed 20 characters");
        }
        return nickname;
    }

    private List<Map<String, Object>> normalizeProjects(Object rawProjects)
    {
        List<Map<String, Object>> normalized = new ArrayList<>();
        if (!(rawProjects instanceof Collection<?> collection))
        {
            return normalized;
        }

        for (Object item : collection)
        {
            if (!(item instanceof Map<?, ?> rawProject))
            {
                continue;
            }

            String id = asString(rawProject.get("id"));
            if (id.isBlank())
            {
                continue;
            }

            Map<String, Object> project = new LinkedHashMap<>();
            project.put("id", id);
            project.put("name", defaultString(asString(rawProject.get("name")), UNTITLED_PROJECT_NAME));
            project.put("sessionIds", normalizeSessionIds(rawProject.get("sessionIds")));
            project.put("collapsed", asBoolean(rawProject.get("collapsed")));
            project.put("createdAt", defaultString(asString(rawProject.get("createdAt")), ""));
            normalized.add(project);
        }

        if (normalized.isEmpty())
        {
            return normalized;
        }

        boolean hasDefaultProject = normalized.stream()
            .anyMatch(project -> DEFAULT_PROJECT_NAME.equals(project.get("name")));
        if (!hasDefaultProject)
        {
            return normalized;
        }

        return normalized;
    }

    private List<String> normalizeSessionIds(Object rawSessionIds)
    {
        LinkedHashSet<String> sessionIds = new LinkedHashSet<>();
        if (rawSessionIds instanceof Collection<?> collection)
        {
            for (Object item : collection)
            {
                String value = asString(item);
                if (!value.isBlank())
                {
                    sessionIds.add(value);
                }
            }
        }
        return new ArrayList<>(sessionIds);
    }

    private Map<String, String> normalizeSessionNames(Object rawSessionNames)
    {
        Map<String, String> sessionNames = new LinkedHashMap<>();
        if (!(rawSessionNames instanceof Map<?, ?> rawMap))
        {
            return sessionNames;
        }

        rawMap.forEach((key, value) -> {
            String sessionId = asString(key);
            String name = asString(value);
            if (!sessionId.isBlank() && !name.isBlank())
            {
                sessionNames.put(sessionId, name);
            }
        });
        return sessionNames;
    }

    private Map<String, Object> castMap(Object value)
    {
        return value instanceof Map<?, ?> rawMap ? new LinkedHashMap<>((Map<String, Object>) rawMap) : new LinkedHashMap<>();
    }

    private String asString(Object value)
    {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private boolean asBoolean(Object value)
    {
        if (value instanceof Boolean bool)
        {
            return bool;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private String defaultString(String value, String fallback)
    {
        return value == null || value.isBlank() ? fallback : value;
    }
}
