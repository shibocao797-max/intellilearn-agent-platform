package com.ruoyi.web.controller.system;

import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.impl.SysUserServiceImpl;
import java.lang.reflect.Field;
import java.sql.DriverManager;
import java.util.UUID;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.*;

/** Uses an isolated schema on an explicitly selected disposable loopback MySQL. */
@EnabledIfEnvironmentVariable(named = "SESSION_TEST_MYSQL_PORT", matches = "[0-9]+")
class ProfileSecurityMysqlIntegrationTest
{
    @Test
    void staleProfileCannotUndoPasswordResetDisableOrDepartmentChange() throws Exception
    {
        int port = Integer.parseInt(System.getenv("SESSION_TEST_MYSQL_PORT"));
        assertTrue(port >= 1024 && port <= 65535);
        String username = System.getenv("SESSION_TEST_MYSQL_USER");
        String password = System.getenv("SESSION_TEST_MYSQL_PASSWORD");
        String base = "jdbc:mysql://127.0.0.1:" + port + "/";
        String options = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        String schema = "session_profile_test_" + UUID.randomUUID().toString().replace("-", "");
        try (var admin = DriverManager.getConnection(base + options, username, password); var sql = admin.createStatement())
        {
            sql.execute("CREATE DATABASE " + schema);
            try
            {
                UnpooledDataSource dataSource = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", base + schema + options, username, password);
                try (var connection = dataSource.getConnection(); var setup = connection.createStatement())
                {
                    setup.execute("CREATE TABLE sys_user (user_id BIGINT PRIMARY KEY, dept_id BIGINT, "
                        + "user_name VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL, "
                        + "password VARCHAR(100), status CHAR(1), nick_name VARCHAR(100), email VARCHAR(100), avatar VARCHAR(255), "
                        + "phonenumber VARCHAR(20), sex CHAR(1), del_flag CHAR(1), login_ip VARCHAR(128), login_date DATETIME, "
                        + "pwd_update_date DATETIME, user_type VARCHAR(2), create_by VARCHAR(64), create_time DATETIME, "
                        + "update_by VARCHAR(64), update_time DATETIME, remark VARCHAR(255))");
                    setup.execute("CREATE TABLE sys_dept (dept_id BIGINT PRIMARY KEY, parent_id BIGINT, ancestors VARCHAR(255), "
                        + "dept_name VARCHAR(100), order_num INT, leader VARCHAR(100), status CHAR(1))");
                    setup.execute("CREATE TABLE sys_user_role (user_id BIGINT, role_id BIGINT)");
                    setup.execute("CREATE TABLE sys_role (role_id BIGINT PRIMARY KEY, role_name VARCHAR(100), role_key VARCHAR(100), "
                        + "role_sort INT, data_scope CHAR(1), status CHAR(1))");
                    setup.execute("INSERT INTO sys_user (user_id,dept_id,user_name,password,status,nick_name,email,avatar,phonenumber,sex,del_flag,"
                        + "login_ip,login_date,pwd_update_date,user_type,create_by,create_time,update_by,update_time,remark) "
                        + "VALUES (42,101,'FixtureUser','old-cached-hash','0','before','before@example.test','',"
                        + "'123','0','0','127.0.0.1',NOW(),NOW(),'00','test',NOW(),'test',NOW(),'')");
                    setup.execute("INSERT INTO sys_dept VALUES (101,0,'0','Test department',0,'','0')");
                }
                Configuration configuration = new Configuration(new Environment("profile-security-test", new JdbcTransactionFactory(), dataSource));
                configuration.getTypeAliasRegistry().registerAlias("SysUser", SysUser.class);
                configuration.getTypeAliasRegistry().registerAlias("SysRole", SysRole.class);
                configuration.getTypeAliasRegistry().registerAlias("SysDept", SysDept.class);
                try (var xml = SysUserMapper.class.getResourceAsStream("/mapper/system/SysUserMapper.xml"))
                {
                    new XMLMapperBuilder(xml, configuration, "mapper/system/SysUserMapper.xml", configuration.getSqlFragments()).parse();
                }
                try (var session = new SqlSessionFactoryBuilder().build(configuration).openSession(true))
                {
                    SysUserServiceImpl service = new SysUserServiceImpl();
                    Field mapper = SysUserServiceImpl.class.getDeclaredField("userMapper");
                    mapper.setAccessible(true);
                    SysUserMapper productionMapper = session.getMapper(SysUserMapper.class);
                    mapper.set(service, productionMapper);
                    SysUser byMixedCaseUsername = productionMapper.selectUserByUserName("fixtureuser");
                    assertNotNull(byMixedCaseUsername, "The production username query must honor utf8mb4_unicode_ci casing");
                    assertEquals(42L, byMixedCaseUsername.getUserId());
                    SysUser staleProfile = new SysUser(42L);
                    staleProfile.setDeptId(101L);
                    staleProfile.setPassword("old-cached-hash");
                    staleProfile.setStatus("0");
                    staleProfile.setNickName("edited-profile");
                    staleProfile.setEmail("after@example.test");
                    staleProfile.setPhonenumber("456");
                    staleProfile.setSex("1");
                    productionMapper.resetUserPwd(42L, "new-reset-hash");
                    productionMapper.updateUserStatus(42L, "1");
                    SysUser transferred = new SysUser(42L);
                    transferred.setDeptId(999L);
                    productionMapper.updateUser(transferred);
                    assertEquals(1, service.updateUserProfile(staleProfile));
                }
                try (var connection = dataSource.getConnection(); var query = connection.createStatement();
                    var rows = query.executeQuery("SELECT dept_id,password,status,nick_name,email,phonenumber,sex FROM sys_user WHERE user_id=42"))
                {
                    assertTrue(rows.next());
                    assertEquals(999L, rows.getLong("dept_id"));
                    assertEquals("new-reset-hash", rows.getString("password"));
                    assertEquals("1", rows.getString("status"));
                    assertEquals("edited-profile", rows.getString("nick_name"));
                    assertEquals("after@example.test", rows.getString("email"));
                    assertEquals("456", rows.getString("phonenumber"));
                    assertEquals("1", rows.getString("sex"));
                }
                try (var connection = dataSource.getConnection(); var update = connection.prepareStatement("UPDATE sys_user SET user_name=? WHERE user_id=?"))
                {
                    update.setString(1, "RenamedFixture");
                    update.setLong(2, 42L);
                    assertEquals(1, update.executeUpdate());
                }
                try (var session = new SqlSessionFactoryBuilder().build(configuration).openSession(true))
                {
                    SysUserMapper productionMapper = session.getMapper(SysUserMapper.class);
                    assertNull(productionMapper.selectUserByUserName("FixtureUser"),
                        "The prior name must stop resolving after a committed rename");
                    assertEquals(42L, productionMapper.selectUserByUserName("renamedfixture").getUserId(),
                        "The current name remains case-insensitive under the column collation");
                }
            }
            finally { sql.execute("DROP DATABASE " + schema); }
        }
    }
}
