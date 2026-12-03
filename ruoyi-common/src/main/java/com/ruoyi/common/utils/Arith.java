package com.ruoyi.common.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Precise floating point arithmetic
 * 
 * @author ruoyi
 */
public class Arith
{

    /** Default division operation precision */
    private static final int DEF_DIV_SCALE = 10;

    /** This class cannot be instantiated */
    private Arith()
    {
    }

    /**
     * Provides precise addition operations.
     * @param v1 summand
     * @param v2 Addend
     * @return sum of two parameters
     */
    public static double add(double v1, double v2)
    {
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        return b1.add(b2).doubleValue();
    }

    /**
     * Provides precise subtraction operations.
     * @param v1 minuend
     * @param v2 subtrahend
     * @return The difference between the two parameters
     */
    public static double sub(double v1, double v2)
    {
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        return b1.subtract(b2).doubleValue();
    }

    /**
     * Provides precise multiplication operations.
     * @param v1 multiplicand
     * @param v2 multiplier
     * @return product of two parameters
     */
    public static double mul(double v1, double v2)
    {
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        return b1.multiply(b2).doubleValue();
    }

    /**
     * Provides (relatively) accurate division operations. When the division cannot be completed, the division operation is accurate to
     * There are 10 digits after the decimal point, and subsequent numbers are rounded off.
     * @param v1 dividend
     * @param v2 divisor
     * @return Quotient of two parameters
     */
    public static double div(double v1, double v2)
    {
        return div(v1, v2, DEF_DIV_SCALE);
    }

    /**
     * Provides (relatively) accurate division operations. When inexhaustible elimination occurs, the parameter scale indicates
     * To determine the precision, subsequent numbers will be rounded off.
     * @param v1 dividend
     * @param v2 divisor
     * @param scale It means that it needs to be accurate to several decimal places.
     * @return Quotient of two parameters
     */
    public static double div(double v1, double v2, int scale)
    {
        if (scale < 0)
        {
            throw new IllegalArgumentException(
                    "The scale must be a positive integer or zero");
        }
        BigDecimal b1 = new BigDecimal(Double.toString(v1));
        BigDecimal b2 = new BigDecimal(Double.toString(v2));
        if (b1.compareTo(BigDecimal.ZERO) == 0)
        {
            return BigDecimal.ZERO.doubleValue();
        }
        return b1.divide(b2, scale, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Provides precise decimal rounding processing.
     * @param v Numbers that need to be rounded
     * @param scale How many decimal places to keep?
     * @return The result after rounding
     */
    public static double round(double v, int scale)
    {
        if (scale < 0)
        {
            throw new IllegalArgumentException(
                    "The scale must be a positive integer or zero");
        }
        BigDecimal b = new BigDecimal(Double.toString(v));
        return b.divide(BigDecimal.ONE, scale, RoundingMode.HALF_UP).doubleValue();
    }
}
