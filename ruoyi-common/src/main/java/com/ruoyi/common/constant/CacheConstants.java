package com.ruoyi.common.constant;

/**
 * Cached key constant
 * 
 * @author ruoyi
 */
public class CacheConstants
{
    /**
     * Login user redis key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * Verification code redis key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /**
     * Parameter management cache key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /**
     * Dictionary management cache key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /**
     * Anti-duplicate submission redis key
     */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /**
     * Current limiting redis key
     */
    public static final String RATE_LIMIT_KEY = "rate_limit:";

    /**
     * Number of incorrect login account passwords redis key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";

    public static final String SPEECH_WS_TICKET_KEY = "speech_ws_ticket:";
}
