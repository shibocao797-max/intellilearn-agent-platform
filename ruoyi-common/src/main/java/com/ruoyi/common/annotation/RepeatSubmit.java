package com.ruoyi.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom annotations prevent repeated submission of forms
 * 
 * @author ruoyi
 *
 */
@Inherited
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RepeatSubmit
{
    /**
     * The interval is (ms). If it is less than this time, it will be considered as a duplicate submission.
     */
    public int interval() default 5000;

    /**
     * Prompt message
     */
    public String message() default "Duplicate submissions are not allowed. Please try again later";
}
