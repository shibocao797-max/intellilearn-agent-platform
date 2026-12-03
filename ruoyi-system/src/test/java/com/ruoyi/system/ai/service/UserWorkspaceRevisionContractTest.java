package com.ruoyi.system.ai.service;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.system.domain.EduUserWorkspace;
import com.ruoyi.system.mapper.EduUserWorkspaceMapper;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class UserWorkspaceRevisionContractTest
{
    private static final Long USER_ID = 42L;

    @Test
    void absentWorkspaceUsesEmptyRevisionAndFirstWriteRequiresIt() throws Exception
    {
        WorkspaceMapper mapper = new WorkspaceMapper();
        UserWorkspaceService service = service(mapper);

        assertEquals("v1:empty", service.getWorkspace(USER_ID).get("revision"));
        service.saveWorkspace(USER_ID, payload("v1:empty", "First device"));
        assertEquals("First device", firstProjectName(service.getWorkspace(USER_ID)));
    }

    @Test
    void revisionHashesExactStoredJsonRatherThanNormalizedProjection() throws Exception
    {
        String raw = "{ \"projects\":[], \"sessionNames\":{}, \"legacy\":{\"kept\":true} }";
        WorkspaceMapper mapper = new WorkspaceMapper();
        mapper.seed(USER_ID, raw);

        Map<String, Object> result = service(mapper).getWorkspace(USER_ID);

        assertEquals("v1:" + sha256(raw), result.get("revision"));
        assertTrue(!JSON.toJSONString(result).contains("legacy"), "revision must be outside normalized business data");
    }

    @Test
    void staleDeviceCannotOverwriteNewerWorkspace() throws Exception
    {
        WorkspaceMapper mapper = new WorkspaceMapper();
        UserWorkspaceService service = service(mapper);
        String revision = (String) service.getWorkspace(USER_ID).get("revision");

        service.saveWorkspace(USER_ID, payload(revision, "Device A"));
        RuntimeException conflict = assertThrows(RuntimeException.class,
            () -> service.saveWorkspace(USER_ID, payload(revision, "Device B")));

        assertConflictCode(conflict, 409);
        assertEquals("Device A", firstProjectName(service.getWorkspace(USER_ID)));
    }

    @Test
    void staleRevisionConflictsEvenWhenSubmittedPayloadMatchesCurrentSnapshot() throws Exception
    {
        WorkspaceMapper mapper = new WorkspaceMapper();
        UserWorkspaceService service = service(mapper);
        String initialRevision = (String) service.getWorkspace(USER_ID).get("revision");
        Map<String, Object> saved = payload(initialRevision, "Same content");
        service.saveWorkspace(USER_ID, saved);

        RuntimeException conflict = assertThrows(RuntimeException.class,
            () -> service.saveWorkspace(USER_ID, payload(initialRevision, "Same content")));

        assertConflictCode(conflict, 409);
    }

    @Test
    void missingRevisionUsesPreconditionRequiredCode() throws Exception
    {
        UserWorkspaceService service = service(new WorkspaceMapper());
        RuntimeException error = assertThrows(RuntimeException.class,
            () -> service.saveWorkspace(USER_ID, payload(null, "No revision")));

        assertConflictCode(error, 428);
    }

    @Test
    void malformedOrUnsupportedRevisionUsesBadRequestCode() throws Exception
    {
        UserWorkspaceService service = service(new WorkspaceMapper());
        for (String revision : List.of("v2:empty", "v1:" + "A".repeat(64), "v1:123"))
        {
            RuntimeException error = assertThrows(RuntimeException.class,
                () -> service.saveWorkspace(USER_ID, payload(revision, "Invalid revision")));
            assertConflictCode(error, 400);
        }
    }

    @Test
    void racingFirstInsertReturnsConflictAndPreservesWinner() throws Exception
    {
        WorkspaceMapper mapper = new WorkspaceMapper();
        mapper.raceNextInsert = true;
        UserWorkspaceService service = service(mapper);

        RuntimeException error = assertThrows(RuntimeException.class,
            () -> service.saveWorkspace(USER_ID, payload("v1:empty", "Losing first write")));

        assertConflictCode(error, 409);
        assertEquals("Other device", firstProjectName(service.getWorkspace(USER_ID)));
    }

    @Test
    void malformedAuthoredProjectIsRejectedInsteadOfSilentlyDropped() throws Exception
    {
        UserWorkspaceService service = service(new WorkspaceMapper());
        Map<String, Object> malformed = payload("v1:empty", "Malformed");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> projects = (List<Map<String, Object>>) malformed.get("projects");
        projects.get(0).put("id", "   ");

        assertThrows(RuntimeException.class, () -> service.saveWorkspace(USER_ID, malformed));
    }

    @Test
    void nullCollectionsAndUnknownAuthoredProjectFieldsAreRejected() throws Exception
    {
        UserWorkspaceService service = service(new WorkspaceMapper());
        for (String field : List.of("projects", "sessionNames"))
        {
            Map<String, Object> malformed = payload("v1:empty", "Invalid");
            malformed.put(field, null);
            assertConflictCode(assertThrows(RuntimeException.class,
                () -> service.saveWorkspace(USER_ID, malformed)), 400);
        }
        Map<String, Object> malformed = payload("v1:empty", "Invalid");
        projects(malformed).get(0).put("unreviewed", "must not disappear");
        assertConflictCode(assertThrows(RuntimeException.class,
            () -> service.saveWorkspace(USER_ID, malformed)), 400);
    }

    @Test
    void requestLimitsCountUnicodeCodePointsAndSerializedUtf8Bytes() throws Exception
    {
        UserWorkspaceService service = service(new WorkspaceMapper());
        Map<String, Object> request = payload("v1:empty", "\uD83D\uDE00".repeat(200));
        Map<String, String> names = new LinkedHashMap<>();
        for (int i = 0; i < 5000; i++) names.put("session-" + i, "a".repeat(190));
        request.put("sessionNames", names);
        Map<String, Object> saved = service.saveWorkspace(USER_ID, request);
        request.put("revision", saved.get("revision"));
        names.replaceAll((id, value) -> "\uD83D\uDE00".repeat(190));
        assertConflictCode(assertThrows(RuntimeException.class,
            () -> service.saveWorkspace(USER_ID, request)), 400);
        assertEquals("\uD83D\uDE00".repeat(200), firstProjectName(service.getWorkspace(USER_ID)));
    }

    @Test
    void projectReferenceAndNameLimitsRejectRatherThanTruncate() throws Exception
    {
        UserWorkspaceService service = service(new WorkspaceMapper());
        Map<String, Object> request = payload("v1:empty", "Boundary");
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 9999; i++) ids.add("session-" + i);
        projects(request).get(0).put("sessionIds", ids);
        Map<String, Object> saved = service.saveWorkspace(USER_ID, request);
        request.put("revision", saved.get("revision"));
        ids.add("too-many");
        assertConflictCode(assertThrows(RuntimeException.class, () -> service.saveWorkspace(USER_ID, request)), 400);
        ids.remove(ids.size() - 1);
        projects(request).get(0).put("name", "x".repeat(201));
        assertConflictCode(assertThrows(RuntimeException.class, () -> service.saveWorkspace(USER_ID, request)), 400);
    }

    @Test
    void revisionIsNeverPersistedAndDuplicateIdsAndUserFieldsAreRejected() throws Exception
    {
        WorkspaceMapper mapper = new WorkspaceMapper();
        UserWorkspaceService service = service(mapper);
        Map<String, Object> request = payload("v1:empty", "Saved");
        Map<String, Object> saved = service.saveWorkspace(USER_ID, request);
        assertTrue(!JSON.parseObject(mapper.workspaceJson).containsKey("revision"));
        request.put("revision", saved.get("revision"));
        request.put("userId", 99L);
        assertConflictCode(assertThrows(RuntimeException.class, () -> service.saveWorkspace(USER_ID, request)), 400);
        request.remove("userId");
        projects(request).add(new LinkedHashMap<>(projects(request).get(0)));
        assertConflictCode(assertThrows(RuntimeException.class, () -> service.saveWorkspace(USER_ID, request)), 400);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> projects(Map<String, Object> request)
    {
        return (List<Map<String, Object>>) request.get("projects");
    }

    private static UserWorkspaceService service(WorkspaceMapper mapper) throws Exception
    {
        UserWorkspaceService service = new UserWorkspaceService();
        Field field = UserWorkspaceService.class.getDeclaredField("workspaceMapper");
        field.setAccessible(true);
        field.set(service, mapper.proxy());
        return service;
    }

    private static Map<String, Object> payload(String revision, String projectName)
    {
        Map<String, Object> project = new LinkedHashMap<>();
        project.put("id", "project-a");
        project.put("name", projectName);
        project.put("sessionIds", new ArrayList<>(List.of("session-a")));
        project.put("collapsed", false);
        project.put("createdAt", "2026-12-03T12:00:00Z");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("revision", revision);
        payload.put("projects", new ArrayList<>(List.of(project)));
        payload.put("sessionNames", new LinkedHashMap<>(Map.of("session-a", "Algebra")));
        payload.put("activeProjectId", "project-a");
        payload.put("activeSessionId", "session-a");
        payload.put("coordinatorNickname", "Study partner");
        return payload;
    }

    private static String firstProjectName(Map<String, Object> workspace)
    {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> projects = (List<Map<String, Object>>) workspace.get("projects");
        return projects.isEmpty() ? "" : String.valueOf(projects.get(0).get("name"));
    }

    private static void assertConflictCode(RuntimeException error, int expected) throws Exception
    {
        Field codeField = findField(error.getClass(), "status");
        if (codeField == null) codeField = findField(error.getClass(), "code");
        if (codeField == null)
        {
            throw new AssertionError("workspace error must expose the numeric status/code " + expected, error);
        }
        codeField.setAccessible(true);
        assertEquals(expected, ((Number) codeField.get(error)).intValue());
    }

    private static Field findField(Class<?> type, String name)
    {
        for (Class<?> current = type; current != null; current = current.getSuperclass())
        {
            try
            {
                return current.getDeclaredField(name);
            }
            catch (NoSuchFieldException ignored)
            {
                // Continue through the exception hierarchy.
            }
        }
        return null;
    }

    private static String sha256(String value) throws Exception
    {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder result = new StringBuilder(hash.length * 2);
        for (byte item : hash) result.append(String.format("%02x", item));
        return result.toString();
    }

    private static final class WorkspaceMapper implements InvocationHandler
    {
        private String workspaceJson;
        private boolean raceNextInsert;

        private EduUserWorkspaceMapper proxy()
        {
            return (EduUserWorkspaceMapper) Proxy.newProxyInstance(
                EduUserWorkspaceMapper.class.getClassLoader(),
                new Class<?>[] { EduUserWorkspaceMapper.class }, this);
        }

        private void seed(Long userId, String raw)
        {
            workspaceJson = raw;
        }

        @Override
        public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args)
        {
            return switch (method.getName())
            {
                case "selectByUserId" -> select((Long) args[0]);
                case "insertWorkspace" -> insert((EduUserWorkspace) args[0]);
                case "updateWorkspaceByUserId" -> update((EduUserWorkspace) args[0]);
                case "updateWorkspaceIfUnchanged" -> compareAndSet((Long) args[0], (String) args[1], (String) args[2]);
                default -> throw new UnsupportedOperationException(method.getName());
            };
        }

        private EduUserWorkspace select(Long userId)
        {
            if (workspaceJson == null) return null;
            EduUserWorkspace row = new EduUserWorkspace();
            row.setUserId(userId);
            row.setWorkspaceJson(workspaceJson);
            return row;
        }

        private int insert(EduUserWorkspace row)
        {
            if (raceNextInsert)
            {
                raceNextInsert = false;
                workspaceJson = JSON.toJSONString(payloadWithoutRevision("Other device"));
                throw new DuplicateKeyException("Duplicate user workspace");
            }
            if (workspaceJson != null) throw new DuplicateKeyException("Duplicate user workspace");
            workspaceJson = row.getWorkspaceJson();
            return 1;
        }

        private int update(EduUserWorkspace row)
        {
            if (workspaceJson == null) return 0;
            workspaceJson = row.getWorkspaceJson();
            return 1;
        }

        private int compareAndSet(Long userId, String expectedJson, String nextJson)
        {
            if (workspaceJson == null || !workspaceJson.equals(expectedJson)) return 0;
            workspaceJson = nextJson;
            return 1;
        }

        private Map<String, Object> payloadWithoutRevision(String name)
        {
            Map<String, Object> value = payload("v1:empty", name);
            value.remove("revision");
            return value;
        }
    }
}
