package com.ruoyi.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Data permission filtering annotations
 * 
 * @author ruoyi
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope
{
    /**
     * User table alias
     */
    public String userAlias() default "";

    /**
     * Alias for department table
     */
    public String deptAlias() default "";

    /**
     * User field name
     */
    public String userField() default "user_id";

    /**
     * Department field name
     */
    public String deptField() default "dept_id";

    /**
     * Permission identifiers used to match the required permissions across multiple roles. Defaults to the @ss permission annotation. Separate multiple permissions with commas.
     */
    public String permission() default "";
}
