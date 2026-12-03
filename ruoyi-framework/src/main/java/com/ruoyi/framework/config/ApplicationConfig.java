package com.ruoyi.framework.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * Program annotation configuration
 *
 * @author ruoyi
 */
@Configuration
// Indicates that the proxy object ,AopContext exposed through the aop framework can access
@EnableAspectJAutoProxy(exposeProxy = true)
// Specify the path of the Mapper class package to be scanned
@MapperScan("com.ruoyi.**.mapper")
public class ApplicationConfig
{
}
