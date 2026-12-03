package com.ruoyi.common.utils.bean;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bean Tools
 * 
 * @author ruoyi
 */
public class BeanUtils extends org.springframework.beans.BeanUtils
{
    /** Bean The subscript starting from the attribute name in the method name */
    private static final int BEAN_METHOD_PROP_INDEX = 3;

    /** * matches the regular expression of the getter method */
    private static final Pattern GET_PATTERN = Pattern.compile("get(\\p{javaUpperCase}\\w*)");

    /** * matches the regular expression of the setter method */
    private static final Pattern SET_PATTERN = Pattern.compile("set(\\p{javaUpperCase}\\w*)");

    /**
     * Bean attribute copy tool method.
     * 
     * @param dest target object
     * @param src source object
     */
    public static void copyBeanProp(Object dest, Object src)
    {
        try
        {
            copyProperties(src, dest);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    /**
     * Get the setter method of the object.
     * 
     * @param obj object
     * @return List of setter methods of the object
     */
    public static List<Method> getSetterMethods(Object obj)
    {
        // setter method list
        List<Method> setterMethods = new ArrayList<Method>();

        // Get all methods
        Method[] methods = obj.getClass().getMethods();

        // Find setter method

        for (Method method : methods)
        {
            Matcher m = SET_PATTERN.matcher(method.getName());
            if (m.matches() && (method.getParameterTypes().length == 1))
            {
                setterMethods.add(method);
            }
        }
        // Return setter method list
        return setterMethods;
    }

    /**
     * Get the getter method of the object.
     * 
     * @param obj object
     * @return List of getter methods of the object
     */

    public static List<Method> getGetterMethods(Object obj)
    {
        // getter method list
        List<Method> getterMethods = new ArrayList<Method>();
        // Get all methods
        Method[] methods = obj.getClass().getMethods();
        // Find getter method
        for (Method method : methods)
        {
            Matcher m = GET_PATTERN.matcher(method.getName());
            if (m.matches() && (method.getParameterTypes().length == 0))
            {
                getterMethods.add(method);
            }
        }
        // Return getter method list
        return getterMethods;
    }

    /**
     * Check whether the attribute names in the Bean method name are equal. <br>
     * For example, the attribute names of getName() and setName() are the same, but the attribute names of getName() and setAge() are different.
     * 
     * @param m1 Method name 1
     * @param m2 Method name 2
     * @return If the attribute name is the same, true will be returned, otherwise false will be returned.
     */

    public static boolean isMethodPropEquals(String m1, String m2)
    {
        return m1.substring(BEAN_METHOD_PROP_INDEX).equals(m2.substring(BEAN_METHOD_PROP_INDEX));
    }
}
