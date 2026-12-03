package com.ruoyi.framework.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.web.filter.CorsFilter;
import com.ruoyi.framework.config.properties.PermitAllUrlProperties;
import com.ruoyi.framework.security.filter.JwtAuthenticationTokenFilter;
import com.ruoyi.framework.security.handle.AuthenticationEntryPointImpl;
import com.ruoyi.framework.security.handle.LogoutSuccessHandlerImpl;

/**
 * spring security configuration
 * 
 * @author ruoyi
 */
@EnableMethodSecurity(prePostEnabled = true, securedEnabled = true)
@Configuration
public class SecurityConfig
{
    /**
     * Authentication failure handling class
     */
    @Autowired
    private AuthenticationEntryPointImpl unauthorizedHandler;

    /**
     * Exit processing class
     */
    @Autowired
    private LogoutSuccessHandlerImpl logoutSuccessHandler;

    /**
     * token certified filter
     */
    @Autowired
    private JwtAuthenticationTokenFilter authenticationTokenFilter;
    
    /**
     * Cross domain filter
     */
    @Autowired
    private CorsFilter corsFilter;

    /**
     * Addresses that allow anonymous access
     */
    @Autowired
    private PermitAllUrlProperties permitAllUrl;

	/**
	 * Authentication implementation
	 */
	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception 
	{
		return authenticationConfiguration.getAuthenticationManager();
	}

    /**
     * anyRequest | matches all request paths
     * access | SpringEl can be accessed when the expression result is true
     * anonymous | can be accessed anonymously
     * denyAll | User cannot access
     * fullyAuthenticated | users are fully authenticated and can access (automatic login for non-remember-me)
     * hasAnyAuthority | If there are parameters and the parameters represent permissions, any one of them can be accessed
     * hasAnyRole | If there are parameters and the parameters represent roles, any one of the roles can access
     * hasAuthority | If there are parameters and the parameters represent permissions, then their permissions can be accessed
     * hasIpAddress | If there are parameters, the parameters represent the IP address. If the user IP matches the parameters, it can be accessed
     * hasRole | If there are parameters and the parameters represent roles, then their roles can access
     * permitAll | Users can access at will
     * rememberMe | allows access to users logged in through remember-me
     * authenticated | Users can access after logging in
     */
    @Bean
    protected SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception
    {
        return httpSecurity
            // CSRF is disabled because session is not used
            .csrf(csrf -> csrf.disable())
            // Disable HTTP response header
            .headers((headersCustomizer) -> {
                headersCustomizer.cacheControl(cache -> cache.disable()).frameOptions(options -> options.sameOrigin());
            })
            // Authentication failure handling class
            .exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler))
            // Based on token, so no need for session
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Annotation tag url allows anonymous access
            .authorizeHttpRequests((requests) -> {
                // Private chat attachments must never be exposed through static resource URLs.
                requests.requestMatchers("/profile/edu-chat/**").denyAll();
                permitAllUrl.getUrls().forEach(url -> requests.requestMatchers(url).permitAll());
                // For login login Register register Verification code captchaImage Allow anonymous access
                requests.requestMatchers("/login", "/register", "/captchaImage").permitAll()
                    // Static resources, accessible anonymously
                    .requestMatchers(HttpMethod.GET, "/", "/*.html", "/**.html", "/**.css", "/**.js",
                        "/profile/ai-generated/**").permitAll()
                    .requestMatchers("/swagger-ui.html", "/v3/api-docs/**", "/swagger-ui/**", "/druid/**").authenticated()
                    // The SSE streaming endpoint must also complete JWT authentication when establishing the connection
                    .requestMatchers("/edu/ai/chat/stream").authenticated()
                    // All requests except the above require authentication and authentication
                    .anyRequest().authenticated();
            })
            // Add Logout filter
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessHandler(logoutSuccessHandler))
            // Add JWT filter
            .addFilterBefore(authenticationTokenFilter, UsernamePasswordAuthenticationFilter.class)
            // Add CORS filter
            .addFilterBefore(corsFilter, JwtAuthenticationTokenFilter.class)
            .addFilterBefore(corsFilter, LogoutFilter.class)
            .build();
    }

    /**
     * Strong hash encryption implementation
     */
    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder()
    {
        return new BCryptPasswordEncoder();
    }
}
