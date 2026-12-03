package com.ruoyi.web.controller.system;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.system.ai.media.AgnesMediaClient;
import com.ruoyi.system.ai.tool.ResourceTool;
import com.ruoyi.system.domain.EduResource;
import com.ruoyi.system.mapper.EduResourceMapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EduResourceControllerSecurityTest
{
    private final RecordingMediaClient media = new RecordingMediaClient();
    private EduResource stored = resource(7L, "video", "{\"videoId\":\"job-owned\"}");
    private EduResource mediaUpdate;

    @AfterEach
    void clearAuthentication()
    {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsProviderPollingWithoutAnOwnedResource() throws Exception
    {
        AjaxResult result = controller().videoStatus("job-owned", null, 1, 0L);
        assertTrue(result.isError());
        assertTrue(media.polledIds.isEmpty(), "Unauthorized polling must never reach the provider");
    }

    @Test
    void rejectsAnotherUsersVideoBeforePolling() throws Exception
    {
        stored.setUserId(8L);
        AjaxResult result = controller().videoStatus("job-owned", 42L, 1, 0L);
        assertTrue(result.isError());
        assertTrue(media.polledIds.isEmpty());
    }

    @Test
    void rejectsAnOwnedResourceWhoseProviderJobDoesNotMatch() throws Exception
    {
        AjaxResult result = controller().videoStatus("job-other", 42L, 1, 0L);
        assertTrue(result.isError());
        assertTrue(media.polledIds.isEmpty());
        assertNull(mediaUpdate);
    }

    @Test
    void rejectsOwnedNonVideoResources() throws Exception
    {
        stored.setType("article");
        assertTrue(controller().videoStatus("job-owned", 42L, 1, 0L).isError());
        assertTrue(media.polledIds.isEmpty());
    }

    @Test
    void rejectsMissingOrMalformedPersistedProviderBinding() throws Exception
    {
        EduResourceController controller = controller();
        for (String content : List.of("not-json", "{}", "{\"videoId\":7}", "{\"videoId\":null}"))
        {
            stored.setContent(content);
            assertTrue(controller.videoStatus("job-owned", 42L, 1, 0L).isError(), content);
        }
        assertTrue(media.polledIds.isEmpty());
    }

    @Test
    void pollsTheBoundJobAndUpdatesOnlyTheCurrentUsersVideo() throws Exception
    {
        AjaxResult result = controller().videoStatus("job-owned", 42L, 1, 0L);
        assertTrue(result.isSuccess());
        assertEquals(List.of("job-owned"), media.polledIds);
        assertNotNull(mediaUpdate);
        assertEquals(42L, mediaUpdate.getId());
        assertEquals(7L, mediaUpdate.getUserId(), "The write must remain scoped after the ownership read");
        assertEquals("https://media.example.test/owned.mp4", mediaUpdate.getSourceUrl());
        assertEquals("job-owned", JSON.parseObject(mediaUpdate.getContent()).getString("videoId"));
        Map<?, ?> data = (Map<?, ?>) result.get("data");
        assertEquals(Boolean.TRUE, data.get("resourceUpdated"));
    }

    @Test
    void preservesTheBoundJobWhenTheProviderOmitsIt() throws Exception
    {
        media.includeVideoId = false;
        EduResourceController controller = controller();
        assertTrue(controller.videoStatus("job-owned", 42L, 1, 0L).isSuccess());
        assertEquals("job-owned", JSON.parseObject(stored.getContent()).getString("videoId"));
        assertTrue(controller.videoStatus("job-owned", 42L, 1, 0L).isSuccess());
        assertEquals(List.of("job-owned", "job-owned"), media.polledIds);
    }

    @Test
    void neverReplacesTheBindingWithAProviderSuppliedId() throws Exception
    {
        media.responseVideoId = "job-other";
        AjaxResult result = controller().videoStatus("job-owned", 42L, 1, 0L);
        assertTrue(result.isSuccess());
        assertEquals("job-owned", JSON.parseObject(stored.getContent()).getString("videoId"));
        assertEquals("job-owned", ((Map<?, ?>) result.get("data")).get("videoId"));
    }

    @Test
    void preservesOpaqueJobIdsWhenSanitizingDisplayText() throws Exception
    {
        String videoId = "Agnes-Video-task";
        stored.setContent(JSON.toJSONString(Map.of("videoId", videoId)));
        AjaxResult result = controller().videoStatus(videoId, 42L, 1, 0L);
        assertTrue(result.isSuccess());
        assertEquals(videoId, JSON.parseObject(stored.getContent()).getString("videoId"));
        assertEquals(videoId, ((Map<?, ?>) result.get("data")).get("videoId"));
    }

    @Test
    void scopesFailedVideoUpdatesToTheOwner() throws Exception
    {
        media.responseStatus = "failed";
        assertTrue(controller().videoStatus("job-owned", 42L, 1, 0L).isSuccess());
        assertNotNull(mediaUpdate);
        assertEquals(7L, mediaUpdate.getUserId());
        assertEquals(ResourceTool.STATUS_REJECTED, mediaUpdate.getStatus());
        assertNull(mediaUpdate.getSourceUrl());
        assertEquals("job-owned", JSON.parseObject(mediaUpdate.getContent()).getString("videoId"));
    }

    @Test
    void scopesTheMediaUpdateSqlByOwnerAndVideoType() throws Exception
    {
        Configuration configuration = new Configuration();
        configuration.getTypeAliasRegistry().registerAlias("EduResource", EduResource.class);
        try (InputStream xml = getClass().getClassLoader().getResourceAsStream("mapper/system/EduResourceMapper.xml"))
        {
            assertNotNull(xml);
            new XMLMapperBuilder(xml, configuration, "mapper/system/EduResourceMapper.xml",
                configuration.getSqlFragments()).parse();
        }
        EduResource update = resource(7L, "video", "{}");
        assertTrue(configuration.hasStatement(
            "com.ruoyi.system.mapper.EduResourceMapper.updateOwnedMediaResource"),
            "Polling requires a separate owner-qualified media update");
        String sql = configuration.getMappedStatement(
                "com.ruoyi.system.mapper.EduResourceMapper.updateOwnedMediaResource")
            .getBoundSql(update).getSql().replaceAll("\\s+", " ").toLowerCase();
        assertTrue(sql.contains("where id = ? and user_id = ?"), sql);
        assertTrue(sql.contains("type = 'video'"), sql);
    }

    @Test
    void isolatesDirectAnimationResponsesAndDisablesCaching() throws Exception
    {
        String html = "<!doctype html><html><script>document.title='Learning'</script></html>";
        stored.setType("animation");
        stored.setContent(html);
        ResponseEntity<String> response = controller().playAnimation(42L);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(html, response.getBody());
        String policy = response.getHeaders().getFirst("Content-Security-Policy");
        assertNotNull(policy);
        assertTrue(policy.contains("sandbox allow-scripts"));
        assertFalse(policy.contains("allow-same-origin"));
        assertTrue(policy.contains("default-src 'none'"));
        assertTrue(policy.contains("form-action 'none'"));
        assertEquals("no-store", response.getHeaders().getFirst("Cache-Control"));
        assertEquals("no-referrer", response.getHeaders().getFirst("Referrer-Policy"));
    }

    @Test
    void disablesCachingForAnimationErrors() throws Exception
    {
        EduResourceController controller = controller();
        ResponseEntity<String> invalidType = controller.playAnimation(42L);
        assertEquals(400, invalidType.getStatusCode().value());
        assertEquals("no-store", invalidType.getHeaders().getFirst("Cache-Control"));
        stored.setUserId(8L);
        ResponseEntity<String> inaccessible = controller.playAnimation(42L);
        assertEquals(404, inaccessible.getStatusCode().value());
        assertEquals("no-store", inaccessible.getHeaders().getFirst("Cache-Control"));
    }

    private EduResourceController controller() throws Exception
    {
        SysUser user = new SysUser();
        user.setUserId(7L);
        user.setUserName("test-student");
        LoginUser principal = new LoginUser(user, Set.of());
        principal.setUserId(7L);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(principal, null));
        EduResourceMapper mapper = (EduResourceMapper) Proxy.newProxyInstance(
            EduResourceMapper.class.getClassLoader(), new Class<?>[]{EduResourceMapper.class},
            (proxy, method, args) -> switch (method.getName())
            {
                case "selectResourceByIdAndUserId" -> stored != null
                    && stored.getId().equals(args[0]) && stored.getUserId().equals(args[1]) ? stored : null;
                case "updateOwnedMediaResource" -> {
                    mediaUpdate = (EduResource) args[0];
                    stored.setContent(mediaUpdate.getContent());
                    yield 1;
                }
                default -> throw new UnsupportedOperationException(method.getName());
            });
        ResourceTool resourceTool = new ResourceTool();
        inject(resourceTool, "eduResourceMapper", mapper);
        EduResourceController controller = new EduResourceController();
        inject(controller, "eduResourceMapper", mapper);
        inject(controller, "agnesMediaClient", media);
        inject(controller, "resourceTool", resourceTool);
        return controller;
    }

    private static EduResource resource(Long owner, String type, String content)
    {
        EduResource resource = new EduResource();
        resource.setId(42L);
        resource.setUserId(owner);
        resource.setType(type);
        resource.setContent(content);
        return resource;
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class RecordingMediaClient extends AgnesMediaClient
    {
        private final java.util.ArrayList<String> polledIds = new java.util.ArrayList<>();
        private boolean includeVideoId = true;
        private String responseVideoId;
        private String responseStatus = "completed";

        @Override
        public Map<String, Object> pollVideoStatus(String videoId, int attempts, long intervalMs)
        {
            polledIds.add(videoId);
            Map<String, Object> status = new LinkedHashMap<>();
            if (includeVideoId)
            {
                status.put("videoId", responseVideoId == null ? videoId : responseVideoId);
            }
            status.put("status", responseStatus);
            status.put("videoUrl", "https://media.example.test/owned.mp4");
            return status;
        }
    }
}
