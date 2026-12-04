package com.ruoyi.web.controller.system;

import com.ruoyi.common.exception.WorkspaceException;
import com.ruoyi.system.ai.service.UserWorkspaceService;
import com.ruoyi.system.domain.EduUserWorkspace;
import com.ruoyi.system.mapper.EduUserWorkspaceMapper;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises production SQL and exception translation using a disposable loopback schema. */
@EnabledIfEnvironmentVariable(named = "WORKSPACE_TEST_MYSQL_PORT", matches = "[0-9]+")
class WorkspaceConflictMysqlIntegrationTest
{
    @Test
    void conditionalSqlUsesExactBytesDespiteCaseInsensitiveColumnCollation() throws Exception
    {
        withMapper(mapper -> {
            String raw = "{ \"projects\": [], \"label\": \"Case\" }";
            EduUserWorkspace row = new EduUserWorkspace();
            row.setUserId(42L);
            row.setWorkspaceJson(raw);
            assertEquals(1, mapper.insertWorkspace(row));
            assertEquals(0, mapper.updateWorkspaceIfUnchanged(42L, raw.replace("Case", "case"), "{}"));
            assertEquals(0, mapper.updateWorkspaceIfUnchanged(42L, raw.replace(" ", ""), "{}"));
            assertEquals(raw, mapper.selectByUserId(42L).getWorkspaceJson());
            assertEquals(1, mapper.updateWorkspaceIfUnchanged(42L, raw, "{}"));
            assertEquals(0, mapper.updateWorkspaceIfUnchanged(42L, raw, "{ }"));
            assertEquals("{}", mapper.selectByUserId(42L).getWorkspaceJson());
        });
    }

    @Test
    void simultaneousFirstInsertsAndUpdatesHaveExactlyOneWinner() throws Exception
    {
        withMapper(mapper -> {
            assertConcurrentOutcome(mapper, "v1:empty", "First");
            UserWorkspaceService reader = service(mapper);
            String revision = (String) reader.getWorkspace(42L).get("revision");
            assertConcurrentOutcome(mapper, revision, "Update");
            String stored = mapper.selectByUserId(42L).getWorkspaceJson();
            assertFalse(stored.contains("revision"));
            assertTrue(stored.contains("Update A") || stored.contains("Update B"));
        });
    }

    private static void assertConcurrentOutcome(EduUserWorkspaceMapper mapper, String revision, String prefix) throws Exception
    {
        CyclicBarrier barrier = new CyclicBarrier(2);
        AtomicInteger reads = new AtomicInteger();
        EduUserWorkspaceMapper synchronizedReads = (EduUserWorkspaceMapper) Proxy.newProxyInstance(
            EduUserWorkspaceMapper.class.getClassLoader(), new Class<?>[] { EduUserWorkspaceMapper.class },
            (proxy, method, args) -> {
                try
                {
                    Object result = method.invoke(mapper, args);
                    if (method.getName().equals("selectByUserId") && reads.incrementAndGet() <= 2)
                        barrier.await(10, TimeUnit.SECONDS);
                    return result;
                }
                catch (InvocationTargetException error) { throw error.getCause(); }
            });
        UserWorkspaceService service = service(synchronizedReads);
        var executor = Executors.newFixedThreadPool(2);
        try
        {
            var first = executor.submit(() -> write(service, revision, prefix + " A"));
            var second = executor.submit(() -> write(service, revision, prefix + " B"));
            List<Integer> statuses = new ArrayList<>(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)));
            Collections.sort(statuses);
            assertEquals(List.of(200, 409), statuses);
        }
        finally
        {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    private static int write(UserWorkspaceService service, String revision, String nickname)
    {
        try
        {
            service.saveWorkspace(42L, Map.of("revision", revision, "coordinatorNickname", nickname));
            return 200;
        }
        catch (WorkspaceException error) { return error.getStatus(); }
    }

    private static UserWorkspaceService service(EduUserWorkspaceMapper mapper) throws Exception
    {
        UserWorkspaceService service = new UserWorkspaceService();
        Field field = UserWorkspaceService.class.getDeclaredField("workspaceMapper");
        field.setAccessible(true);
        field.set(service, mapper);
        return service;
    }

    private static void withMapper(CheckedMapperAction action) throws Exception
    {
        int port = Integer.parseInt(System.getenv("WORKSPACE_TEST_MYSQL_PORT"));
        assertTrue(port >= 1024 && port <= 65535);
        String username = System.getenv("WORKSPACE_TEST_MYSQL_USER");
        String password = System.getenv("WORKSPACE_TEST_MYSQL_PASSWORD");
        assertNotNull(username, "An explicit disposable MySQL username is required");
        assertNotNull(password, "An explicit disposable MySQL password is required");
        String base = "jdbc:mysql://127.0.0.1:" + port + "/";
        String options = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        String schema = "workspace_conflict_test_" + UUID.randomUUID().toString().replace("-", "");
        try (var admin = DriverManager.getConnection(base + options, username, password); var sql = admin.createStatement())
        {
            sql.execute("CREATE DATABASE " + schema + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            try
            {
                UnpooledDataSource dataSource = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", base + schema + options, username, password);
                try (var connection = dataSource.getConnection(); var setup = connection.createStatement())
                {
                    setup.execute("CREATE TABLE edu_user_workspace (id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                        + "user_id BIGINT NOT NULL UNIQUE, workspace_json LONGTEXT NOT NULL, create_time DATETIME, update_time DATETIME)");
                }
                Configuration configuration = new Configuration(new Environment("workspace-conflict-test", new SpringManagedTransactionFactory(), dataSource));
                configuration.getTypeAliasRegistry().registerAlias("EduUserWorkspace", EduUserWorkspace.class);
                try (var xml = EduUserWorkspaceMapper.class.getResourceAsStream("/mapper/system/EduUserWorkspaceMapper.xml"))
                {
                    assertNotNull(xml);
                    new XMLMapperBuilder(xml, configuration, "mapper/system/EduUserWorkspaceMapper.xml", configuration.getSqlFragments()).parse();
                }
                SqlSessionTemplate template = new SqlSessionTemplate(new SqlSessionFactoryBuilder().build(configuration));
                action.run(template.getMapper(EduUserWorkspaceMapper.class));
            }
            finally { sql.execute("DROP DATABASE " + schema); }
        }
    }

    @FunctionalInterface
    private interface CheckedMapperAction
    {
        void run(EduUserWorkspaceMapper mapper) throws Exception;
    }
}
