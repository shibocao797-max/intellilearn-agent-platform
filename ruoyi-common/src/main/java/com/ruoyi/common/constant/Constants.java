package com.ruoyi.common.constant;

import java.util.Locale;
import io.jsonwebtoken.Claims;

/**
 * Common constant information
 * 
 * @author ruoyi
 */
public class Constants
{
    /**
     * UTF-8 character set
     */
    public static final String UTF8 = "UTF-8";

    /**
     * GBK character set
     */
    public static final String GBK = "GBK";

    /**
     * system language
     */
    public static final Locale DEFAULT_LOCALE = Locale.ENGLISH;

    /**
     * www main domain
     */
    public static final String WWW = "www.";

    /**
     * http request
     */
    public static final String HTTP = "http://";

    /**
     * https request
     */
    public static final String HTTPS = "https://";

    /**
     * universal success mark
     */
    public static final String SUCCESS = "0";

    /**
     * Common failure flag
     */
    public static final String FAIL = "1";

    /**
     * Login successful
     */
    public static final String LOGIN_SUCCESS = "Success";

    /**
     * Log out
     */
    public static final String LOGOUT = "Logout";

    /**
     * Register
     */
    public static final String REGISTER = "Register";

    /**
     * Login failed
     */
    public static final String LOGIN_FAIL = "Error";

    /**
     * All permission identifiers
     */
    public static final String ALL_PERMISSION = "*:*:*";

    /**
     * Administrator role permission ID
     */
    public static final String SUPER_ADMIN = "admin";

    /**
     * role permission separator
     */
    public static final String ROLE_DELIMITER = ",";

    /**
     * permission identifier separator
     */
    public static final String PERMISSION_DELIMITER = ",";

    /**
     * Verification code validity period (minutes)
     */
    public static final Integer CAPTCHA_EXPIRATION = 2;

    /**
     * token
     */
    public static final String TOKEN = "token";

    /**
     * token prefix
     */
    public static final String TOKEN_PREFIX = "Bearer ";

    /**
     * token prefix
     */
    public static final String LOGIN_USER_KEY = "login_user_key";

    /**
     * User ID
     */
    public static final String JWT_USERID = "userid";

    /**
     * Username
     */
    public static final String JWT_USERNAME = Claims.SUBJECT;

    /**
     * User avatar
     */
    public static final String JWT_AVATAR = "avatar";

    /**
     * creation time
     */
    public static final String JWT_CREATED = "created";

    /**
     * User permissions
     */
    public static final String JWT_AUTHORITIES = "authorities";

    /**
     * Resource mapping path prefix
     */
    public static final String RESOURCE_PREFIX = "/profile";

    /**
     * RMI remote method call
     */
    public static final String LOOKUP_RMI = "rmi:";

    /**
     * LDAP remote method call
     */
    public static final String LOOKUP_LDAP = "ldap:";

    /**
     * LDAPS remote method call
     */
    public static final String LOOKUP_LDAPS = "ldaps:";

    /**
     * Automatically identify json object whitelist configuration (only parsed package names are allowed, the smaller the range, the safer)
     */
    public static final String[] JSON_WHITELIST_STR = { "com.ruoyi" };

    /**
     * Scheduled task whitelist configuration (only the package names that are allowed to be accessed, you can add it yourself if needed)
     */
    public static final String[] JOB_WHITELIST_STR = { "com.ruoyi.quartz.task" };

    /**
     * Disallowed invocation targets for scheduled tasks
     */
    public static final String[] JOB_ERROR_STR = { "java.net.URL", "javax.naming.InitialContext", "org.yaml.snakeyaml",
            "org.springframework", "org.apache", "com.ruoyi.common.utils.file", "com.ruoyi.common.config", "com.ruoyi.generator" };

    /**
     * Department related constants
     */
    public static class Dept
    {
        /**
         * All data permissions
         */
        public static final String DATA_SCOPE_ALL = "1";

        /**
         * Custom data permissions
         */
        public static final String DATA_SCOPE_CUSTOM = "2";

        /**
         * Department data permissions
         */
        public static final String DATA_SCOPE_DEPT = "3";

        /**
         * Data permissions for departments and below
         */
        public static final String DATA_SCOPE_DEPT_AND_CHILD = "4";

        /**
         * Only personal data permissions
         */
        public static final String DATA_SCOPE_SELF = "5";
    }
}
