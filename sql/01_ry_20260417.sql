-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: localhost    Database: ry-vue
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `user_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'User ID',
  `dept_id` bigint DEFAULT NULL COMMENT 'Department ID',
  `user_name` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Username',
  `nick_name` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Display name',
  `user_type` varchar(2) COLLATE utf8mb4_unicode_ci DEFAULT '00' COMMENT 'User type (00: system user)',
  `email` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Email address',
  `phonenumber` varchar(11) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Phone number',
  `sex` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Gender (0: male, 1: female, 2: unspecified)',
  `avatar` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Avatar URL',
  `password` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Password',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Account status (0: active, 1: disabled)',
  `del_flag` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Deletion flag (0: present, 2: deleted)',
  `login_ip` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Last login IP',
  `login_date` datetime DEFAULT NULL COMMENT 'Last login time',
  `pwd_update_date` datetime DEFAULT NULL COMMENT 'Last password update',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Notes',
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Users';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` (`user_id`, `dept_id`, `user_name`, `nick_name`, `user_type`, `email`, `phonenumber`, `sex`, `avatar`, `password`, `status`, `del_flag`, `login_ip`, `login_date`, `pwd_update_date`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,103,'admin','RuoYi','00','ry@163.com','15888888888','1','','$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2','0','0','127.0.0.1','2026-06-17 15:33:14','2026-06-17 09:44:16','admin','2026-06-17 09:44:16','',NULL,'Administrator');
INSERT INTO `sys_user` (`user_id`, `dept_id`, `user_name`, `nick_name`, `user_type`, `email`, `phonenumber`, `sex`, `avatar`, `password`, `status`, `del_flag`, `login_ip`, `login_date`, `pwd_update_date`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,105,'ry','RuoYi','00','ry@qq.com','15666666666','1','','$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2','0','0','127.0.0.1','2026-06-17 09:44:16','2026-06-17 09:44:16','admin','2026-06-17 09:44:16','',NULL,'Tester');
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `role_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Role ID',
  `role_name` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Role name',
  `role_key` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Role permission key',
  `role_sort` int NOT NULL COMMENT 'Display order',
  `data_scope` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '1' COMMENT 'Data scope (1: all, 2: custom, 3: own department, 4: own department and descendants)',
  `menu_check_strictly` tinyint(1) DEFAULT '1' COMMENT 'Link parent and child menu selections',
  `dept_check_strictly` tinyint(1) DEFAULT '1' COMMENT 'Link parent and child department selections',
  `status` char(1) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Role status (0: active, 1: disabled)',
  `del_flag` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Deletion flag (0: present, 2: deleted)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Notes',
  PRIMARY KEY (`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Roles';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role`
--

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'Super Administrator','admin',1,'1',1,1,'0','0','admin','2026-06-17 09:44:17','',NULL,'Super Administrator');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'Standard Role','common',2,'2',1,1,'0','0','admin','2026-06-17 09:44:17','',NULL,'Standard Role');
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_menu`
--

DROP TABLE IF EXISTS `sys_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu` (
  `menu_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Menu ID',
  `menu_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Menu name',
  `parent_id` bigint DEFAULT '0' COMMENT 'Parent menu ID',
  `order_num` int DEFAULT '0' COMMENT 'Display order',
  `path` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Route path',
  `component` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Component path',
  `query` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Route parameters',
  `route_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Route name',
  `is_frame` int DEFAULT '1' COMMENT 'External link (0: yes, 1: no)',
  `is_cache` int DEFAULT '0' COMMENT 'Cache enabled (0: yes, 1: no)',
  `menu_type` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Menu type (M: directory, C: menu, F: button)',
  `visible` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Menu visibility (0: visible, 1: hidden)',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Menu status (0: active, 1: disabled)',
  `perms` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Permission key',
  `icon` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '#' COMMENT 'Menu icon',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Notes',
  PRIMARY KEY (`menu_id`)
) ENGINE=InnoDB AUTO_INCREMENT=2000 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Menus and permissions';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_menu`
--

LOCK TABLES `sys_menu` WRITE;
/*!40000 ALTER TABLE `sys_menu` DISABLE KEYS */;
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'System Management',0,1,'system',NULL,'','',1,0,'M','0','0','','system','admin','2026-06-17 09:44:17','',NULL,'System management directory');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'System Monitoring',0,2,'monitor',NULL,'','',1,0,'M','0','0','','monitor','admin','2026-06-17 09:44:17','',NULL,'System monitoring directory');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'System Tools',0,3,'tool',NULL,'','',1,0,'M','0','0','','tool','admin','2026-06-17 09:44:17','',NULL,'System tools directory');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'RuoYi Website',0,4,'http://ruoyi.vip',NULL,'','',0,0,'M','0','0','','guide','admin','2026-06-17 09:44:17','',NULL,'RuoYi website address');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (100,'Users',1,1,'user','system/user/index','','',1,0,'C','0','0','system:user:list','user','admin','2026-06-17 09:44:17','',NULL,'User management menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (101,'Roles',1,2,'role','system/role/index','','',1,0,'C','0','0','system:role:list','peoples','admin','2026-06-17 09:44:17','',NULL,'Role management menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (102,'Menus',1,3,'menu','system/menu/index','','',1,0,'C','0','0','system:menu:list','tree-table','admin','2026-06-17 09:44:17','',NULL,'Menu management menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (103,'Departments',1,4,'dept','system/dept/index','','',1,0,'C','0','0','system:dept:list','tree','admin','2026-06-17 09:44:17','',NULL,'Department management menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (104,'Positions',1,5,'post','system/post/index','','',1,0,'C','0','0','system:post:list','post','admin','2026-06-17 09:44:17','',NULL,'Position management menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (105,'Dictionaries',1,6,'dict','system/dict/index','','',1,0,'C','0','0','system:dict:list','dict','admin','2026-06-17 09:44:17','',NULL,'Dictionary management menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (106,'Configuration',1,7,'config','system/config/index','','',1,0,'C','0','0','system:config:list','edit','admin','2026-06-17 09:44:17','',NULL,'Configuration menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (107,'Notices',1,8,'notice','system/notice/index','','',1,0,'C','0','0','system:notice:list','message','admin','2026-06-17 09:44:17','',NULL,'Notices menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (108,'Logs',1,9,'log','','','',1,0,'M','0','0','','log','admin','2026-06-17 09:44:17','',NULL,'Log management menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (109,'Online Users',2,1,'online','monitor/online/index','','',1,0,'C','0','0','monitor:online:list','online','admin','2026-06-17 09:44:17','',NULL,'Online users menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (110,'Scheduled Jobs',2,2,'job','monitor/job/index','','',1,0,'C','0','0','monitor:job:list','job','admin','2026-06-17 09:44:17','',NULL,'Scheduled jobs menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (111,'Database Monitoring',2,3,'druid','monitor/druid/index','','',1,0,'C','0','0','monitor:druid:list','druid','admin','2026-06-17 09:44:17','',NULL,'Database monitoring menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (112,'Server Monitoring',2,4,'server','monitor/server/index','','',1,0,'C','0','0','monitor:server:list','server','admin','2026-06-17 09:44:17','',NULL,'Server monitoring menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (113,'Cache Monitoring',2,5,'cache','monitor/cache/index','','',1,0,'C','0','0','monitor:cache:list','redis','admin','2026-06-17 09:44:17','',NULL,'Cache monitoring menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (114,'Cache Entries',2,6,'cacheList','monitor/cache/list','','',1,0,'C','0','0','monitor:cache:list','redis-list','admin','2026-06-17 09:44:17','',NULL,'Cache entries menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (115,'Form Builder',3,1,'build','tool/build/index','','',1,0,'C','0','0','tool:build:list','build','admin','2026-06-17 09:44:17','',NULL,'Form builder menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (116,'Code Generator',3,2,'gen','tool/gen/index','','',1,0,'C','0','0','tool:gen:list','code','admin','2026-06-17 09:44:17','',NULL,'Code generator menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (117,'API Explorer',3,3,'swagger','tool/swagger/index','','',1,0,'C','0','0','tool:swagger:list','swagger','admin','2026-06-17 09:44:17','',NULL,'API explorer menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (500,'Operation Logs',108,1,'operlog','monitor/operlog/index','','',1,0,'C','0','0','monitor:operlog:list','form','admin','2026-06-17 09:44:17','',NULL,'Operation logs menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (501,'Login Logs',108,2,'logininfor','monitor/logininfor/index','','',1,0,'C','0','0','monitor:logininfor:list','logininfor','admin','2026-06-17 09:44:17','',NULL,'Login logs menu');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1000,'View Users',100,1,'','','','',1,0,'F','0','0','system:user:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1001,'Add User',100,2,'','','','',1,0,'F','0','0','system:user:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1002,'Edit User',100,3,'','','','',1,0,'F','0','0','system:user:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1003,'Delete User',100,4,'','','','',1,0,'F','0','0','system:user:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1004,'Export Users',100,5,'','','','',1,0,'F','0','0','system:user:export','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1005,'Import Users',100,6,'','','','',1,0,'F','0','0','system:user:import','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1006,'Reset Password',100,7,'','','','',1,0,'F','0','0','system:user:resetPwd','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1007,'View Roles',101,1,'','','','',1,0,'F','0','0','system:role:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1008,'Add Role',101,2,'','','','',1,0,'F','0','0','system:role:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1009,'Edit Role',101,3,'','','','',1,0,'F','0','0','system:role:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1010,'Delete Role',101,4,'','','','',1,0,'F','0','0','system:role:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1011,'Export Roles',101,5,'','','','',1,0,'F','0','0','system:role:export','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1012,'View Menus',102,1,'','','','',1,0,'F','0','0','system:menu:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1013,'Add Menu',102,2,'','','','',1,0,'F','0','0','system:menu:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1014,'Edit Menu',102,3,'','','','',1,0,'F','0','0','system:menu:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1015,'Delete Menu',102,4,'','','','',1,0,'F','0','0','system:menu:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1016,'View Departments',103,1,'','','','',1,0,'F','0','0','system:dept:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1017,'Add Department',103,2,'','','','',1,0,'F','0','0','system:dept:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1018,'Edit Department',103,3,'','','','',1,0,'F','0','0','system:dept:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1019,'Delete Department',103,4,'','','','',1,0,'F','0','0','system:dept:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1020,'View Positions',104,1,'','','','',1,0,'F','0','0','system:post:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1021,'Add Position',104,2,'','','','',1,0,'F','0','0','system:post:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1022,'Edit Position',104,3,'','','','',1,0,'F','0','0','system:post:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1023,'Delete Position',104,4,'','','','',1,0,'F','0','0','system:post:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1024,'Export Positions',104,5,'','','','',1,0,'F','0','0','system:post:export','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1025,'View Dictionaries',105,1,'#','','','',1,0,'F','0','0','system:dict:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1026,'Add Dictionary',105,2,'#','','','',1,0,'F','0','0','system:dict:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1027,'Edit Dictionary',105,3,'#','','','',1,0,'F','0','0','system:dict:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1028,'Delete Dictionary',105,4,'#','','','',1,0,'F','0','0','system:dict:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1029,'Export Dictionaries',105,5,'#','','','',1,0,'F','0','0','system:dict:export','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1030,'View Configuration',106,1,'#','','','',1,0,'F','0','0','system:config:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1031,'Add Configuration',106,2,'#','','','',1,0,'F','0','0','system:config:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1032,'Edit Configuration',106,3,'#','','','',1,0,'F','0','0','system:config:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1033,'Delete Configuration',106,4,'#','','','',1,0,'F','0','0','system:config:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1034,'Export Configuration',106,5,'#','','','',1,0,'F','0','0','system:config:export','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1035,'View Notices',107,1,'#','','','',1,0,'F','0','0','system:notice:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1036,'Add Notice',107,2,'#','','','',1,0,'F','0','0','system:notice:add','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1037,'Edit Notice',107,3,'#','','','',1,0,'F','0','0','system:notice:edit','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1038,'Delete Notice',107,4,'#','','','',1,0,'F','0','0','system:notice:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1039,'View Operations',500,1,'#','','','',1,0,'F','0','0','monitor:operlog:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1040,'Delete Operations',500,2,'#','','','',1,0,'F','0','0','monitor:operlog:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1041,'Export Logs',500,3,'#','','','',1,0,'F','0','0','monitor:operlog:export','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1042,'View Login Logs',501,1,'#','','','',1,0,'F','0','0','monitor:logininfor:query','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1043,'Delete Login Logs',501,2,'#','','','',1,0,'F','0','0','monitor:logininfor:remove','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1044,'Export Logs',501,3,'#','','','',1,0,'F','0','0','monitor:logininfor:export','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1045,'Unlock Account',501,4,'#','','','',1,0,'F','0','0','monitor:logininfor:unlock','#','admin','2026-06-17 09:44:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1046,'View Online Users',109,1,'#','','','',1,0,'F','0','0','monitor:online:query','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1047,'Force Multiple Users Offline',109,2,'#','','','',1,0,'F','0','0','monitor:online:batchLogout','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1048,'Force User Offline',109,3,'#','','','',1,0,'F','0','0','monitor:online:forceLogout','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1049,'View Jobs',110,1,'#','','','',1,0,'F','0','0','monitor:job:query','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1050,'Add Job',110,2,'#','','','',1,0,'F','0','0','monitor:job:add','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1051,'Edit Job',110,3,'#','','','',1,0,'F','0','0','monitor:job:edit','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1052,'Delete Job',110,4,'#','','','',1,0,'F','0','0','monitor:job:remove','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1053,'Change Status',110,5,'#','','','',1,0,'F','0','0','monitor:job:changeStatus','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1054,'Export Jobs',110,6,'#','','','',1,0,'F','0','0','monitor:job:export','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1055,'View Generation Settings',116,1,'#','','','',1,0,'F','0','0','tool:gen:query','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1056,'Edit Generation Settings',116,2,'#','','','',1,0,'F','0','0','tool:gen:edit','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1057,'Delete Generation Settings',116,3,'#','','','',1,0,'F','0','0','tool:gen:remove','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1058,'Import Tables',116,4,'#','','','',1,0,'F','0','0','tool:gen:import','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1059,'Preview Code',116,5,'#','','','',1,0,'F','0','0','tool:gen:preview','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1060,'Generate Code',116,6,'#','','','',1,0,'F','0','0','tool:gen:code','#','admin','2026-06-17 09:44:18','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1100,'AI Learning',0,1,'edu',NULL,NULL,'',1,0,'M','0','0',NULL,'education','admin','2026-06-17 09:49:23','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1101,'AI Chat',1100,1,'chat','edu/chat/index',NULL,'EduChat',1,0,'C','0','0','edu:chat:list','online','admin','2026-06-17 09:49:23','admin','2026-06-17 10:45:28','');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1102,'Learner Profile',1100,2,'profile','edu/profile/index',NULL,'EduProfile',1,0,'C','0','0','edu:profile:list','user','admin','2026-06-17 09:49:23','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1103,'Learning Resources',1100,3,'resource','edu/resource/list',NULL,'EduResource',1,0,'C','0','0','edu:resource:list','list','admin','2026-06-17 09:49:23','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1104,'Quiz Practice',1100,4,'quiz','edu/quiz/index',NULL,'EduQuiz',1,0,'C','0','0','edu:quiz:list','edit','admin','2026-06-17 09:49:23','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1105,'Learning Reports',1100,5,'report','edu/report/index',NULL,'EduReport',1,0,'C','0','0','edu:report:list','chart','admin','2026-06-17 09:49:23','',NULL,'');
/*!40000 ALTER TABLE `sys_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dept`
--

DROP TABLE IF EXISTS `sys_dept`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dept` (
  `dept_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Department ID',
  `parent_id` bigint DEFAULT '0' COMMENT 'Parent department ID',
  `ancestors` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Ancestor IDs',
  `dept_name` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Department name',
  `order_num` int DEFAULT '0' COMMENT 'Display order',
  `leader` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Manager',
  `phone` varchar(11) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Contact phone',
  `email` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Email',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Department status (0: active, 1: disabled)',
  `del_flag` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Deletion flag (0: present, 2: deleted)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  PRIMARY KEY (`dept_id`)
) ENGINE=InnoDB AUTO_INCREMENT=200 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Departments';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dept`
--

LOCK TABLES `sys_dept` WRITE;
/*!40000 ALTER TABLE `sys_dept` DISABLE KEYS */;
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (100,0,'0','RuoYi Technology',0,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (101,100,'0,100','Shenzhen Headquarters',1,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (102,100,'0,100','Changsha Branch',2,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (103,101,'0,100,101','Research and Development',1,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (104,101,'0,100,101','Marketing',2,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (105,101,'0,100,101','Quality Assurance',3,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (106,101,'0,100,101','Finance',4,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (107,101,'0,100,101','Operations',5,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (108,102,'0,100,102','Marketing',1,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (109,102,'0,100,102','Finance',2,'RuoYi','15888888888','ry@qq.com','0','0','admin','2026-06-17 09:44:16','',NULL);
/*!40000 ALTER TABLE `sys_dept` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_post`
--

DROP TABLE IF EXISTS `sys_post`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_post` (
  `post_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Position ID',
  `post_code` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Position code',
  `post_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Position name',
  `post_sort` int NOT NULL COMMENT 'Display order',
  `status` char(1) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Status (0: active, 1: disabled)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Notes',
  PRIMARY KEY (`post_id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Positions';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_post`
--

LOCK TABLES `sys_post` WRITE;
/*!40000 ALTER TABLE `sys_post` DISABLE KEYS */;
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'ceo','Chairperson',1,'0','admin','2026-06-17 09:44:16','',NULL,'');
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'se','Project Manager',2,'0','admin','2026-06-17 09:44:16','',NULL,'');
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'hr','Human Resources',3,'0','admin','2026-06-17 09:44:16','',NULL,'');
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'user','Staff Member',4,'0','admin','2026-06-17 09:44:17','',NULL,'');
/*!40000 ALTER TABLE `sys_post` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_menu`
--

DROP TABLE IF EXISTS `sys_role_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_menu` (
  `role_id` bigint NOT NULL COMMENT 'Role ID',
  `menu_id` bigint NOT NULL COMMENT 'Menu ID',
  PRIMARY KEY (`role_id`,`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Role-menu associations';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_menu`
--

LOCK TABLES `sys_role_menu` WRITE;
/*!40000 ALTER TABLE `sys_role_menu` DISABLE KEYS */;
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,1100);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,1101);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,1102);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,1103);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,1104);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,1105);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,2);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,3);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,4);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,100);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,101);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,102);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,103);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,104);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,105);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,106);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,107);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,108);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,109);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,110);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,111);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,112);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,113);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,114);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,115);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,116);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,117);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,500);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,501);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1000);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1001);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1002);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1003);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1004);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1005);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1006);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1007);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1008);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1009);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1010);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1011);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1012);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1013);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1014);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1015);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1016);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1017);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1018);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1019);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1020);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1021);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1022);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1023);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1024);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1025);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1026);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1027);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1028);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1029);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1030);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1031);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1032);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1033);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1034);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1035);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1036);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1037);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1038);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1039);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1040);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1041);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1042);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1043);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1044);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1045);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1046);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1047);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1048);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1049);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1050);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1051);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1052);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1053);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1054);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1055);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1056);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1057);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1058);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1059);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1060);
/*!40000 ALTER TABLE `sys_role_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_dept`
--

DROP TABLE IF EXISTS `sys_role_dept`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_dept` (
  `role_id` bigint NOT NULL COMMENT 'Role ID',
  `dept_id` bigint NOT NULL COMMENT 'Department ID',
  PRIMARY KEY (`role_id`,`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Role-department associations';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_dept`
--

LOCK TABLES `sys_role_dept` WRITE;
/*!40000 ALTER TABLE `sys_role_dept` DISABLE KEYS */;
INSERT INTO `sys_role_dept` (`role_id`, `dept_id`) VALUES (2,100);
INSERT INTO `sys_role_dept` (`role_id`, `dept_id`) VALUES (2,101);
INSERT INTO `sys_role_dept` (`role_id`, `dept_id`) VALUES (2,105);
/*!40000 ALTER TABLE `sys_role_dept` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `user_id` bigint NOT NULL COMMENT 'User ID',
  `role_id` bigint NOT NULL COMMENT 'Role ID',
  PRIMARY KEY (`user_id`,`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User-role associations';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_role`
--

LOCK TABLES `sys_user_role` WRITE;
/*!40000 ALTER TABLE `sys_user_role` DISABLE KEYS */;
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1,1);
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (2,2);
/*!40000 ALTER TABLE `sys_user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_post`
--

DROP TABLE IF EXISTS `sys_user_post`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_post` (
  `user_id` bigint NOT NULL COMMENT 'User ID',
  `post_id` bigint NOT NULL COMMENT 'Position ID',
  PRIMARY KEY (`user_id`,`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User-position associations';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_post`
--

LOCK TABLES `sys_user_post` WRITE;
/*!40000 ALTER TABLE `sys_user_post` DISABLE KEYS */;
INSERT INTO `sys_user_post` (`user_id`, `post_id`) VALUES (1,1);
INSERT INTO `sys_user_post` (`user_id`, `post_id`) VALUES (2,2);
/*!40000 ALTER TABLE `sys_user_post` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_type`
--

DROP TABLE IF EXISTS `sys_dict_type`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_type` (
  `dict_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Dictionary ID',
  `dict_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Dictionary name',
  `dict_type` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Dictionary type',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Status (0: active, 1: disabled)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Notes',
  PRIMARY KEY (`dict_id`),
  UNIQUE KEY `dict_type` (`dict_type`)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Dictionary types';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_type`
--

LOCK TABLES `sys_dict_type` WRITE;
/*!40000 ALTER TABLE `sys_dict_type` DISABLE KEYS */;
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'User Gender','sys_user_sex','0','admin','2026-06-17 09:44:19','',NULL,'User gender options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'Menu Visibility','sys_show_hide','0','admin','2026-06-17 09:44:19','',NULL,'Menu visibility options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'System Switch','sys_normal_disable','0','admin','2026-06-17 09:44:19','',NULL,'System switch options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'Job Status','sys_job_status','0','admin','2026-06-17 09:44:19','',NULL,'Job status options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,'Job Group','sys_job_group','0','admin','2026-06-17 09:44:19','',NULL,'Job group options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,'Yes or No','sys_yes_no','0','admin','2026-06-17 09:44:19','',NULL,'Yes or no options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,'Notice Type','sys_notice_type','0','admin','2026-06-17 09:44:19','',NULL,'Notice type options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (8,'Notice Status','sys_notice_status','0','admin','2026-06-17 09:44:19','',NULL,'Notice status options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9,'Operation Type','sys_oper_type','0','admin','2026-06-17 09:44:19','',NULL,'Operation type options');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (10,'System Status','sys_common_status','0','admin','2026-06-17 09:44:19','',NULL,'Login status options');
/*!40000 ALTER TABLE `sys_dict_type` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_data`
--

DROP TABLE IF EXISTS `sys_dict_data`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_data` (
  `dict_code` bigint NOT NULL AUTO_INCREMENT COMMENT 'Dictionary entry ID',
  `dict_sort` int DEFAULT '0' COMMENT 'Dictionary entry order',
  `dict_label` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Dictionary label',
  `dict_value` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Dictionary value',
  `dict_type` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Dictionary type',
  `css_class` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'CSS class (additional styles)',
  `list_class` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Table display style',
  `is_default` char(1) COLLATE utf8mb4_unicode_ci DEFAULT 'N' COMMENT 'Default value (Y: yes, N: no)',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Status (0: active, 1: disabled)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Notes',
  PRIMARY KEY (`dict_code`)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Dictionary entries';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_data`
--

LOCK TABLES `sys_dict_data` WRITE;
/*!40000 ALTER TABLE `sys_dict_data` DISABLE KEYS */;
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,1,'Male','0','sys_user_sex','','','Y','0','admin','2026-06-17 09:44:20','',NULL,'Male gender');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,2,'Female','1','sys_user_sex','','','N','0','admin','2026-06-17 09:44:20','',NULL,'Female gender');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,3,'Unspecified','2','sys_user_sex','','','N','0','admin','2026-06-17 09:44:20','',NULL,'Unspecified gender');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,1,'Visible','0','sys_show_hide','','primary','Y','0','admin','2026-06-17 09:44:20','',NULL,'Show menu');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,2,'Hidden','1','sys_show_hide','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Hide menu');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,1,'Active','0','sys_normal_disable','','primary','Y','0','admin','2026-06-17 09:44:20','',NULL,'Active status');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,2,'Disabled','1','sys_normal_disable','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Disabled status');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (8,1,'Active','0','sys_job_status','','primary','Y','0','admin','2026-06-17 09:44:20','',NULL,'Active status');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9,2,'Paused','1','sys_job_status','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Disabled status');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (10,1,'Default','DEFAULT','sys_job_group','','','Y','0','admin','2026-06-17 09:44:20','',NULL,'Default group');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (11,2,'System','SYSTEM','sys_job_group','','','N','0','admin','2026-06-17 09:44:20','',NULL,'System group');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (12,1,'Yes','Y','sys_yes_no','','primary','Y','0','admin','2026-06-17 09:44:20','',NULL,'Default: yes');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (13,2,'No','N','sys_yes_no','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Default: no');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (14,1,'Notification','1','sys_notice_type','','warning','Y','0','admin','2026-06-17 09:44:20','',NULL,'Notification');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (15,2,'Announcement','2','sys_notice_type','','success','N','0','admin','2026-06-17 09:44:20','',NULL,'Announcement');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (16,1,'Active','0','sys_notice_status','','primary','Y','0','admin','2026-06-17 09:44:20','',NULL,'Active status');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (17,2,'Closed','1','sys_notice_status','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Closed status');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (18,99,'Other','0','sys_oper_type','','info','N','0','admin','2026-06-17 09:44:20','',NULL,'Other operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (19,1,'Add','1','sys_oper_type','','info','N','0','admin','2026-06-17 09:44:20','',NULL,'Add operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (20,2,'Edit','2','sys_oper_type','','info','N','0','admin','2026-06-17 09:44:20','',NULL,'Edit operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (21,3,'Delete','3','sys_oper_type','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Delete operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (22,4,'Authorize','4','sys_oper_type','','primary','N','0','admin','2026-06-17 09:44:20','',NULL,'Authorization operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (23,5,'Export','5','sys_oper_type','','warning','N','0','admin','2026-06-17 09:44:20','',NULL,'Export operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (24,6,'Import','6','sys_oper_type','','warning','N','0','admin','2026-06-17 09:44:20','',NULL,'Import operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (25,7,'Force Offline','7','sys_oper_type','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Force offline operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (26,8,'Generate Code','8','sys_oper_type','','warning','N','0','admin','2026-06-17 09:44:20','',NULL,'Code generation operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (27,9,'Clear Data','9','sys_oper_type','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Clear data operation');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (28,1,'Success','0','sys_common_status','','primary','N','0','admin','2026-06-17 09:44:20','',NULL,'Active status');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (29,2,'Failure','1','sys_common_status','','danger','N','0','admin','2026-06-17 09:44:20','',NULL,'Disabled status');
/*!40000 ALTER TABLE `sys_dict_data` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_config`
--

DROP TABLE IF EXISTS `sys_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_config` (
  `config_id` int NOT NULL AUTO_INCREMENT COMMENT 'Configuration ID',
  `config_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Configuration name',
  `config_key` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Configuration key',
  `config_value` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Configuration value',
  `config_type` char(1) COLLATE utf8mb4_unicode_ci DEFAULT 'N' COMMENT 'Built-in setting (Y: yes, N: no)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Notes',
  PRIMARY KEY (`config_id`)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='System configuration';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_config`
--

LOCK TABLES `sys_config` WRITE;
/*!40000 ALTER TABLE `sys_config` DISABLE KEYS */;
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'Main layout: default skin','sys.index.skinName','skin-blue','Y','admin','2026-06-17 09:44:20','',NULL,'Blue: skin-blue; green: skin-green; purple: skin-purple; red: skin-red; yellow: skin-yellow');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'User management: initial account password','sys.user.initPassword','CHANGE_ME_BEFORE_USE','Y','admin','2026-06-17 09:44:20','',NULL,'After database import, replace this value with a strong random password in system configuration');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'Main layout: sidebar theme','sys.index.sideTheme','theme-dark','Y','admin','2026-06-17 09:44:20','',NULL,'Dark theme: theme-dark; light theme: theme-light');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'Self-service accounts: CAPTCHA','sys.account.captchaEnabled','true','Y','admin','2026-06-17 09:44:20','',NULL,'Enable CAPTCHA verification (true: enabled, false: disabled)');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,'Self-service accounts: user registration','sys.account.registerUser','true','Y','admin','2026-06-17 09:44:20','',NULL,'Allow user registration (true: enabled, false: disabled)');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,'Login: blocked IP addresses','sys.login.blackIPList','','Y','admin','2026-06-17 09:44:20','',NULL,'Separate blocked IP patterns with semicolons; supports wildcard (*) and subnet matching');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,'User management: initial password change policy','sys.account.initPasswordModify','1','Y','admin','2026-06-17 09:44:20','',NULL,'0: no reminder; 1: prompt at login when the initial password has not been changed');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (8,'User management: password expiration interval','sys.account.passwordValidateDays','0','Y','admin','2026-06-17 09:44:20','',NULL,'Password validity in days: 0 means unlimited; otherwise enter an integer greater than 0 and less than 365. Prompt for a password change at login after this interval.');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9,'User management: permitted password characters','sys.account.chrtype','0','Y','admin','2026-06-17 09:44:20','',NULL,'0: any characters (default); 1: digits 0-9 only; 2: letters a-z and A-Z only; 3: letters and digits required; 4: letters, digits, and special characters required (supported: ~!@#$%^&*()-=_+)');
/*!40000 ALTER TABLE `sys_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_oper_log`
--

DROP TABLE IF EXISTS `sys_oper_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_oper_log` (
  `oper_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Log ID',
  `title` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Module title',
  `business_type` int DEFAULT '0' COMMENT 'Operation type (0: other, 1: add, 2: edit, 3: delete)',
  `method` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Method name',
  `request_method` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'HTTP method',
  `operator_type` int DEFAULT '0' COMMENT 'Operator type (0: other, 1: backend user, 2: mobile user)',
  `oper_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Operator',
  `dept_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Department name',
  `oper_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Request URL',
  `oper_ip` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Host IP address',
  `oper_location` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Operation location',
  `oper_param` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Request parameters',
  `json_result` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Response data',
  `status` int DEFAULT '0' COMMENT 'Operation status (0: success, 1: error)',
  `error_msg` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Error message',
  `oper_time` datetime DEFAULT NULL COMMENT 'Operation time',
  `cost_time` bigint DEFAULT '0' COMMENT 'Elapsed time',
  PRIMARY KEY (`oper_id`),
  KEY `idx_sys_oper_log_bt` (`business_type`),
  KEY `idx_sys_oper_log_s` (`status`),
  KEY `idx_sys_oper_log_ot` (`oper_time`)
) ENGINE=InnoDB AUTO_INCREMENT=101 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Operation logs';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_oper_log`
--

LOCK TABLES `sys_oper_log` WRITE;
/*!40000 ALTER TABLE `sys_oper_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_oper_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_logininfor`
--

DROP TABLE IF EXISTS `sys_logininfor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_logininfor` (
  `info_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Access ID',
  `user_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Username',
  `ipaddr` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Login IP address',
  `login_location` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Login location',
  `browser` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Browser type',
  `os` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Operating system',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Login status (0: success, 1: failure)',
  `msg` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Message',
  `login_time` datetime DEFAULT NULL COMMENT 'Access time',
  PRIMARY KEY (`info_id`),
  KEY `idx_sys_logininfor_s` (`status`),
  KEY `idx_sys_logininfor_lt` (`login_time`)
) ENGINE=InnoDB AUTO_INCREMENT=113 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='System access logs';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_logininfor`
--

LOCK TABLES `sys_logininfor` WRITE;
/*!40000 ALTER TABLE `sys_logininfor` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_logininfor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_job`
--

DROP TABLE IF EXISTS `sys_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_job` (
  `job_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Job ID',
  `job_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'Job name',
  `job_group` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DEFAULT' COMMENT 'Job group',
  `invoke_target` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Invocation target',
  `cron_expression` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Cron expression',
  `misfire_policy` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '3' COMMENT 'Misfire policy (1: run immediately, 2: run once, 3: skip)',
  `concurrent` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '1' COMMENT 'Concurrent execution (0: allowed, 1: prohibited)',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Status (0: active, 1: paused)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Notes',
  PRIMARY KEY (`job_id`,`job_name`,`job_group`)
) ENGINE=InnoDB AUTO_INCREMENT=100 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Scheduled jobs';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_job`
--

LOCK TABLES `sys_job` WRITE;
/*!40000 ALTER TABLE `sys_job` DISABLE KEYS */;
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'System Default (No Arguments)','DEFAULT','ryTask.ryNoParams','0/10 * * * * ?','3','1','1','admin','2026-06-17 09:44:20','',NULL,'');
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'System Default (One Argument)','DEFAULT','ryTask.ryParams(\'ry\')','0/15 * * * * ?','3','1','1','admin','2026-06-17 09:44:20','',NULL,'');
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'System Default (Multiple Arguments)','DEFAULT','ryTask.ryMultipleParams(\'ry\', true, 2000L, 316.50D, 100)','0/20 * * * * ?','3','1','1','admin','2026-06-17 09:44:20','',NULL,'');
/*!40000 ALTER TABLE `sys_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_job_log`
--

DROP TABLE IF EXISTS `sys_job_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_job_log` (
  `job_log_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Job log ID',
  `job_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Job name',
  `job_group` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Job group',
  `invoke_target` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Invocation target',
  `job_message` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Log message',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Execution status (0: success, 1: failure)',
  `exception_info` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Exception details',
  `start_time` datetime DEFAULT NULL COMMENT 'Execution started at',
  `end_time` datetime DEFAULT NULL COMMENT 'Execution ended at',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  PRIMARY KEY (`job_log_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Scheduled job logs';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_job_log`
--

LOCK TABLES `sys_job_log` WRITE;
/*!40000 ALTER TABLE `sys_job_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_job_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_notice`
--

DROP TABLE IF EXISTS `sys_notice`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_notice` (
  `notice_id` int NOT NULL AUTO_INCREMENT COMMENT 'Notice ID',
  `notice_title` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Notice title',
  `notice_type` char(1) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Notice type (1: notification, 2: announcement)',
  `notice_content` longblob COMMENT 'Notice content',
  `status` char(1) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT 'Notice status (0: active, 1: closed)',
  `create_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT NULL COMMENT 'Created at',
  `update_by` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT NULL COMMENT 'Updated at',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Notes',
  PRIMARY KEY (`notice_id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Notices';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_notice`
--

LOCK TABLES `sys_notice` WRITE;
/*!40000 ALTER TABLE `sys_notice` DISABLE KEYS */;
INSERT INTO `sys_notice` (`notice_id`, `notice_title`, `notice_type`, `notice_content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'RuoYi Release Update (2018-07-01)','2',_binary 'Release notes','0','admin','2026-06-17 09:44:21','',NULL,'Administrator');
INSERT INTO `sys_notice` (`notice_id`, `notice_title`, `notice_type`, `notice_content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'RuoYi Overnight Maintenance (2018-07-01)','1',_binary 'Maintenance details','0','admin','2026-06-17 09:44:21','',NULL,'Administrator');
INSERT INTO `sys_notice` (`notice_id`, `notice_title`, `notice_type`, `notice_content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'RuoYi Open-Source Framework Overview','1',_binary '<p><span style=\"color: rgb(230, 0, 0);\">Project Overview</span></p><p><font color=\"#333333\">RuoYi is an open-source administration framework tailored to enterprise applications. It provides an integrated foundation that reduces development costs and improves productivity. Features include user management, role management, departments, menus, configuration, dictionaries, </font><span style=\"color: rgb(51, 51, 51);\">positions</span><span style=\"color: rgb(51, 51, 51);\">, scheduled jobs</span><span style=\"color: rgb(51, 51, 51);\">, </span><span style=\"color: rgb(51, 51, 51);\">server monitoring, login logs, operation logs, and code generation. It also supports multiple data sources, data permissions, internationalization, Redis caching, Docker deployment, slider CAPTCHA, third-party sign-in, distributed transactions, </span><font color=\"#333333\">distributed file storage</font><span style=\"color: rgb(51, 51, 51);\">, and database sharding.</span></p><p><img src=\"https://foruda.gitee.com/images/1773931848342439032/a4d22313_1815095.png\" style=\"width: 64px;\"><br></p><p><span style=\"color: rgb(230, 0, 0);\">Website and Demos</span></p><p><span style=\"color: rgb(51, 51, 51);\">RuoYi website: &nbsp;</span><a href=\"http://ruoyi.vip\" target=\"_blank\">http://ruoyi.vip</a><a href=\"http://ruoyi.vip\" target=\"_blank\"></a></p><p><span style=\"color: rgb(51, 51, 51);\">RuoYi documentation: &nbsp;</span><a href=\"http://doc.ruoyi.vip\" target=\"_blank\">http://doc.ruoyi.vip</a><br></p><p><span style=\"color: rgb(51, 51, 51);\">Demo (integrated version): &nbsp;</span><a href=\"http://demo.ruoyi.vip\" target=\"_blank\">http://demo.ruoyi.vip</a></p><p><span style=\"color: rgb(51, 51, 51);\">Demo (separate frontend and backend): &nbsp;</span><a href=\"http://vue.ruoyi.vip\" target=\"_blank\">http://vue.ruoyi.vip</a></p><p><span style=\"color: rgb(51, 51, 51);\">Demo (microservices version): &nbsp;</span><a href=\"http://cloud.ruoyi.vip\" target=\"_blank\">http://cloud.ruoyi.vip</a></p><p><span style=\"color: rgb(51, 51, 51);\">Demo (mobile version): &nbsp;</span><a href=\"http://h5.ruoyi.vip\" target=\"_blank\">http://h5.ruoyi.vip</a></p><p><br style=\"color: rgb(48, 49, 51); font-family: &quot;Helvetica Neue&quot;, Helvetica, Arial, sans-serif; font-size: 12px;\"></p>','0','admin','2026-06-17 09:44:21','',NULL,'Administrator');
/*!40000 ALTER TABLE `sys_notice` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_notice_read`
--

DROP TABLE IF EXISTS `sys_notice_read`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_notice_read` (
  `read_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Read receipt ID',
  `notice_id` int NOT NULL COMMENT 'Notice ID',
  `user_id` bigint NOT NULL COMMENT 'User ID',
  `read_time` datetime NOT NULL COMMENT 'Read at',
  `deleted_time` datetime DEFAULT NULL COMMENT 'Hidden by current user at',
  PRIMARY KEY (`read_id`),
  UNIQUE KEY `uk_user_notice` (`user_id`,`notice_id`) COMMENT 'One record per user and notice'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Notice read receipts';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_notice_read`
--

LOCK TABLES `sys_notice_read` WRITE;
/*!40000 ALTER TABLE `sys_notice_read` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_notice_read` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'ry-vue'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-06-17 16:34:44
