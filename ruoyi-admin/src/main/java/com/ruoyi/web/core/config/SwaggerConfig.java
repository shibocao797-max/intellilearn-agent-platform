package com.ruoyi.web.core.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.ruoyi.common.config.RuoYiConfig;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Interface configuration of Swagger2
 * 
 * @author ruoyi
 */
@Configuration
public class SwaggerConfig
{
    /** System basic configuration */
    @Autowired
    private RuoYiConfig ruoyiConfig;
    
    /**
     * Custom OpenAPI object
     */
    @Bean
    public OpenAPI customOpenApi()
    {
        return new OpenAPI().components(new Components()
            // Set authentication request headers
            .addSecuritySchemes("apikey", securityScheme()))
            .addSecurityItem(new SecurityRequirement().addList("apikey"))
            .info(getApiInfo());
    }
    
    @Bean
    public SecurityScheme securityScheme()
    {
        return new SecurityScheme()
            .type(SecurityScheme.Type.APIKEY)
            .name("Authorization")
            .in(SecurityScheme.In.HEADER)
            .scheme("Bearer");
    }
    
    /**
     * Add summary information
     */
    public Info getApiInfo()
    {
        return new Info()
            // Set title
            .title("IntelliLearn API")
            // Description
            .description("Education AI multi-agent learning services")
            // Author information
            .contact(new Contact().name(ruoyiConfig.getName()))
            // version
            .version("Version:" + ruoyiConfig.getVersion());
    }
}
