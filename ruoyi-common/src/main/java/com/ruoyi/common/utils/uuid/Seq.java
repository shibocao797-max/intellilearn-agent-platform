package com.ruoyi.common.utils.uuid;

import java.util.concurrent.atomic.AtomicInteger;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;

/**
 * @author ruoyi sequence generation class
 */
public class Seq
{
    // Generic sequence type
    public static final String commSeqType = "COMMON";

    // Upload sequence type
    public static final String uploadSeqType = "UPLOAD";

    // Common interface sequence number
    private static AtomicInteger commSeq = new AtomicInteger(1);

    // Upload interface sequence number
    private static AtomicInteger uploadSeq = new AtomicInteger(1);

    // Machine identification
    private static final String machineCode = "A";

    /**
     * Get universal serial number
     * 
     * @return sequence value
     */
    public static String getId()
    {
        return getId(commSeqType);
    }
    
    /**
     * Default 16 digit serial number yyMMddHHmmss + digit machine identification + 3 length circularly increasing string
     * 
     * @return sequence value
     */
    public static String getId(String type)
    {
        AtomicInteger atomicInt = commSeq;
        if (uploadSeqType.equals(type))
        {
            atomicInt = uploadSeq;
        }
        return getId(atomicInt, 3);
    }

    /**
     * Universal interface serial number yyMMddHHmmss + One-digit machine identification + length length circularly increasing string
     * 
     * @param atomicInt sequence number
     * @param length Numeric length
     * @return sequence value
     */
    public static String getId(AtomicInteger atomicInt, int length)
    {
        String result = DateUtils.dateTimeNow();
        result += machineCode;
        result += getSeq(atomicInt, length);
        return result;
    }

    /**
     * The sequence circularly increments the string [1, 10 to the power of (length) ), and left-fills the length digits with 0
     * 
     * @return sequence value
     */
    private synchronized static String getSeq(AtomicInteger atomicInt, int length)
    {
        // Get the value first and then +1
        int value = atomicInt.getAndIncrement();

        // If the updated value is > =10 raised to the power of (length), it will be reset to 1
        int maxSeq = (int) Math.pow(10, length);
        if (atomicInt.get() >= maxSeq)
        {
            atomicInt.set(1);
        }
        // Convert to a string, use 0 to left-fill
        return StringUtils.padl(value, length);
    }
}
