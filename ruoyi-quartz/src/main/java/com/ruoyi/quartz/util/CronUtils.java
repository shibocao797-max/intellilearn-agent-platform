package com.ruoyi.quartz.util;

import java.text.ParseException;
import java.util.Date;
import org.quartz.CronExpression;

/**
 * cron expression tool class
 * 
 * @author ruoyi
 *
 */
public class CronUtils
{
    /**
     * Returns a Boolean value representing the validity of a given Cron expression
     *
     * @param cronExpression Cron expression
     * @return boolean Is the expression valid?
     */
    public static boolean isValid(String cronExpression)
    {
        return CronExpression.isValidExpression(cronExpression);
    }

    /**
     * Returns a string value , indicating that the message is invalid Cron expression gives validity
     *
     * @param cronExpression Cron expression
     * @return String Returns expression error description , if invalid. Returns null if valid.
     */
    public static String getInvalidMessage(String cronExpression)
    {
        try
        {
            new CronExpression(cronExpression);
            return null;
        }
        catch (ParseException pe)
        {
            return pe.getMessage();
        }
    }

    /**
     * Returns the next execution time based on the given Cron expression
     *
     * @param cronExpression Cron expression
     * @return Date Next Cron expression execution time
     */
    public static Date getNextExecution(String cronExpression)
    {
        try
        {
            CronExpression cron = new CronExpression(cronExpression);
            return cron.getNextValidTimeAfter(new Date(System.currentTimeMillis()));
        }
        catch (ParseException e)
        {
            throw new IllegalArgumentException(e.getMessage());
        }
    }
}
