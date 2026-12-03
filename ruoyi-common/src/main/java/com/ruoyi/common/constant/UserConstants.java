package com.ruoyi.common.constant;

/**
 * User constant information
 * 
 * @author ruoyi
 */
public class UserConstants
{
    /**
     * The unique identifier of the system user within the platform
     */
    public static final String SYS_USER = "SYS_USER";

    /** normal state */
    public static final String NORMAL = "0";

    /** Abnormal state */
    public static final String EXCEPTION = "1";

    /** User ban status */
    public static final String USER_DISABLE = "1";

    /** Active role status */
    public static final String ROLE_NORMAL = "0";

    /** Disabled role status */
    public static final String ROLE_DISABLE = "1";

    /** Department normal status */
    public static final String DEPT_NORMAL = "0";

    /** Department inactive status */
    public static final String DEPT_DISABLE = "1";

    /** Dictionary normal state */
    public static final String DICT_NORMAL = "0";

    /** Is it the system default (yes) */
    public static final String YES = "Y";

    /** Whether to link to the menu (yes) */
    public static final String YES_FRAME = "0";

    /** Whether to link to the menu (no) */
    public static final String NO_FRAME = "1";

    /** Menu type (catalogue) */
    public static final String TYPE_DIR = "M";

    /** Menu type (menu) */
    public static final String TYPE_MENU = "C";

    /** Menu type (button) */
    public static final String TYPE_BUTTON = "F";

    /** Layout component identification */
    public final static String LAYOUT = "Layout";
    
    /** ParentView component identification */
    public final static String PARENT_VIEW = "ParentView";

    /** InnerLink component identification */
    public final static String INNER_LINK = "InnerLink";

    /** Verify whether the return ID is unique */
    public final static boolean UNIQUE = true;
    public final static boolean NOT_UNIQUE = false;

    /**
     * Username length limit
     */
    public static final int USERNAME_MIN_LENGTH = 2;
    public static final int USERNAME_MAX_LENGTH = 20;

    /**
     * Password length limit
     */
    public static final int PASSWORD_MIN_LENGTH = 5;
    public static final int PASSWORD_MAX_LENGTH = 20;
}
