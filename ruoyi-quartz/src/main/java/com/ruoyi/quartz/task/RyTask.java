package com.ruoyi.quartz.task;

import org.springframework.stereotype.Component;
import com.ruoyi.common.utils.StringUtils;

/**
 * Scheduled task scheduling test
 * 
 * @author ruoyi
 */
@Component("ryTask")
public class RyTask
{
    public void ryMultipleParams(String s, Boolean b, Long l, Double d, Integer i)
    {
        System.out.println(StringUtils.format("Invoking multiple-argument method: string {}, boolean {}, long {}, double {}, integer {}", s, b, l, d, i));
    }

    public void ryParams(String params)
    {
        System.out.println("Invoking method with argument: " + params);
    }

    public void ryNoParams()
    {
        System.out.println("Invoking method without arguments");
    }
}
