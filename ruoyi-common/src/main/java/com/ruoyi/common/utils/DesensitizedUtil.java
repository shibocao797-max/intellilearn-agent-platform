package com.ruoyi.common.utils;

/**
 * Desensitization tools
 *
 * @author ruoyi
 */
public class DesensitizedUtil
{
    /**
     * All characters in the password are replaced with *, for example: ******
     *
     * @param password Password
     * @return Desensitized password
     */
    public static String password(String password)
    {
        if (StringUtils.isBlank(password))
        {
            return StringUtils.EMPTY;
        }
        return StringUtils.repeat('*', password.length());
    }

    /**
     * Use * instead in the middle of the license plate. If it is the wrong license plate, it will not be processed.
     *
     * @param carLicense Complete license plate number
     * @return Desensitized license plate
     */
    public static String carLicense(String carLicense)
    {
        if (StringUtils.isBlank(carLicense))
        {
            return StringUtils.EMPTY;
        }
        // Ordinary license plate
        if (carLicense.length() == 7)
        {
            carLicense = StringUtils.hide(carLicense, 3, 6);
        }
        else if (carLicense.length() == 8)
        {
            // New energy license plate
            carLicense = StringUtils.hide(carLicense, 3, 7);
        }
        return carLicense;
    }
}
