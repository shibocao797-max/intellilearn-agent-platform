package com.ruoyi.common.utils.uuid;

/**
 * ID generator tool class
 * 
 * @author ruoyi
 */
public class IdUtils
{
    /**
     * Get random UUID
     * 
     * @return Random UUID
     */
    public static String randomUUID()
    {
        return UUID.randomUUID().toString();
    }

    /**
     * Simplified UUID, with horizontal lines removed
     * 
     * @return Simplified UUID, with horizontal lines removed
     */
    public static String simpleUUID()
    {
        return UUID.randomUUID().toString(true);
    }

    /**
     * Get random UUID and use ThreadLocalRandom with better performance to generate UUID
     * 
     * @return Random UUID
     */
    public static String fastUUID()
    {
        return UUID.fastUUID().toString();
    }

    /**
     * Simplified UUID, with the horizontal lines removed, using ThreadLocalRandom with better performance to generate UUID
     * 
     * @return Simplified UUID, with horizontal lines removed
     */
    public static String fastSimpleUUID()
    {
        return UUID.fastUUID().toString(true);
    }
}
