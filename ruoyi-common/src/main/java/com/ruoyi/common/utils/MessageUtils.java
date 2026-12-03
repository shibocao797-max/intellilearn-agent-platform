package com.ruoyi.common.utils;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import com.ruoyi.common.utils.spring.SpringUtils;

/**
 * Get i18n resource file
 * 
 * @author ruoyi
 */
public class MessageUtils
{
    /**
     * Get the message according to the message key and parameters and delegate it to spring messageSource
     *
     * @param code message key
     * @param args parameters
     * @return Get internationalized translation value
     */
    public static String message(String code, Object... args)
    {
        MessageSource messageSource = SpringUtils.getBean(MessageSource.class);
        return messageSource.getMessage(code, args, LocaleContextHolder.getLocale());
    }
}
