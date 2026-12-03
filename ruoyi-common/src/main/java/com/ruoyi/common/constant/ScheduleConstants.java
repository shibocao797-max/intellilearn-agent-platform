package com.ruoyi.common.constant;

/**
 * Task scheduling common constants
 * 
 * @author ruoyi
 */
public class ScheduleConstants
{
    public static final String TASK_CLASS_NAME = "TASK_CLASS_NAME";

    /** Execution target key */
    public static final String TASK_PROPERTIES = "TASK_PROPERTIES";

    /** Default */
    public static final String MISFIRE_DEFAULT = "0";

    /** Trigger execution immediately */
    public static final String MISFIRE_IGNORE_MISFIRES = "1";

    /** Trigger an execution */
    public static final String MISFIRE_FIRE_AND_PROCEED = "2";

    /** Do not trigger immediately after a misfire */
    public static final String MISFIRE_DO_NOTHING = "3";

    public enum Status
    {
        /**
         * normal
         */
        NORMAL("0"),
        /**
         * pause
         */
        PAUSE("1");

        private String value;

        private Status(String value)
        {
            this.value = value;
        }

        public String getValue()
        {
            return value;
        }
    }
}
