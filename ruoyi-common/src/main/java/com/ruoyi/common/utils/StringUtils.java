package com.ruoyi.common.utils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.Strings;
import org.springframework.util.AntPathMatcher;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.text.StrFormatter;

/**
 * String utility class
 * 
 * @author ruoyi
 */
@SuppressWarnings("deprecation")
public class StringUtils extends org.apache.commons.lang3.StringUtils
{
    /** empty string */
    private static final String NULLSTR = "";

    /** Underline */
    private static final char SEPARATOR = '_';

    /** asterisk */
    private static final char ASTERISK = '*';

    /**
     * Get the parameter is not null
     * 
     * @param value defaultValue value to be judged
     * @return value return value
     */
    public static <T> T nvl(T value, T defaultValue)
    {
        return value != null ? value : defaultValue;
    }

    /**
     * * determines whether a Collection is empty, including List, Set, and Queue
     * 
     * @param coll Collection to be judged
     * @return true if empty; otherwise false
     */
    public static boolean isEmpty(Collection<?> coll)
    {
        return isNull(coll) || coll.isEmpty();
    }

    /**
     * * determines whether a Collection is not empty, including List, Set, and Queue
     * 
     * @param coll Collection to be judged
     * @return true if nonempty; otherwise false
     */
    public static boolean isNotEmpty(Collection<?> coll)
    {
        return !isEmpty(coll);
    }

    /**
     * * determines whether an object array is empty
     * 
     * @param objects Array of objects to be judged
     ** @return true: empty false: not empty
     */
    public static boolean isEmpty(Object[] objects)
    {
        return isNull(objects) || (objects.length == 0);
    }

    /**
     * * determines whether an object array is non-empty
     * 
     * @param objects Array of objects to be judged
     * @return true if nonempty; otherwise false
     */
    public static boolean isNotEmpty(Object[] objects)
    {
        return !isEmpty(objects);
    }

    /**
     * * determines whether a Map is empty
     * 
     * @param map Map to be judged
     * @return true if empty; otherwise false
     */
    public static boolean isEmpty(Map<?, ?> map)
    {
        return isNull(map) || map.isEmpty();
    }

    /**
     * * determines whether a Map is empty
     * 
     * @param map Map to be judged
     * @return true if nonempty; otherwise false
     */
    public static boolean isNotEmpty(Map<?, ?> map)
    {
        return !isEmpty(map);
    }

    /**
     * * determines whether a string is an empty string
     * 
     * @param str String
     * @return true if empty; otherwise false
     */
    public static boolean isEmpty(String str)
    {
        return isNull(str) || NULLSTR.equals(str.trim());
    }

    /**
     * * Determines whether a string is a non-empty string
     * 
     * @param str String
     * @return true if the string is nonempty; otherwise false
     */
    public static boolean isNotEmpty(String str)
    {
        return !isEmpty(str);
    }

    /**
     * * determines whether an object is empty
     * 
     * @param object Object
     * @return true if empty; otherwise false
     */
    public static boolean isNull(Object object)
    {
        return object == null;
    }

    /**
     * * determines whether an object is non-null
     * 
     * @param object Object
     * @return true if nonempty; otherwise false
     */
    public static boolean isNotNull(Object object)
    {
        return !isNull(object);
    }

    /**
     * * determines whether an object is an array type (Java basic type array)
     * 
     * @param object object
     * @return true if the object is an array; otherwise false
     */
    public static boolean isArray(Object object)
    {
        return isNotNull(object) && object.getClass().isArray();
    }

    /**
     * remove spaces
     */
    public static String trim(String str)
    {
        return (str == null ? "" : str.trim());
    }

    /**
     * Replace the characters in the specified range of the specified string with "*"
     *
     * @param str string
     * @param startInclude Start position (inclusive)
     * @param endExclude end position (not included)
     * @return Replaced string
     */
    public static String hide(CharSequence str, int startInclude, int endExclude)
    {
        if (isEmpty(str))
        {
            return NULLSTR;
        }
        final int strLength = str.length();
        if (startInclude > strLength)
        {
            return NULLSTR;
        }
        if (endExclude > strLength)
        {
            endExclude = strLength;
        }
        if (startInclude > endExclude)
        {
            // If the starting position is greater than the ending position, do not replace
            return NULLSTR;
        }
        final char[] chars = new char[strLength];
        for (int i = 0; i < strLength; i++)
        {
            if (i >= startInclude && i < endExclude)
            {
                chars[i] = ASTERISK;
            }
            else
            {
                chars[i] = str.charAt(i);
            }
        }
        return new String(chars);
    }

    /**
     * Extract a substring
     * 
     * @param str string
     * @param start start
     * @return result
     */
    public static String substring(final String str, int start)
    {
        if (str == null)
        {
            return NULLSTR;
        }

        if (start < 0)
        {
            start = str.length() + start;
        }

        if (start < 0)
        {
            start = 0;
        }
        if (start > str.length())
        {
            return NULLSTR;
        }

        return str.substring(start);
    }

    /**
     * Extract a substring
     * 
     * @param str string
     * @param start start
     * @param end end
     * @return result
     */
    public static String substring(final String str, int start, int end)
    {
        if (str == null)
        {
            return NULLSTR;
        }

        if (end < 0)
        {
            end = str.length() + end;
        }
        if (start < 0)
        {
            start = str.length() + start;
        }

        if (end > str.length())
        {
            end = str.length();
        }

        if (start > end)
        {
            return NULLSTR;
        }

        if (start < 0)
        {
            start = 0;
        }
        if (end < 0)
        {
            end = 0;
        }

        return str.substring(start, end);
    }

    /**
     * Find the substring between the first occurrence of `open` and the last occurrence of `close` in the string
     * 
     * @param str The source string
     * @param open start string
     * @param close end string
     * @return Extracted substring
     */
    public static String substringBetweenLast(final String str, final String open, final String close)
    {
        if (isEmpty(str) || isEmpty(open) || isEmpty(close))
        {
            return NULLSTR;
        }
        final int start = str.indexOf(open);
        if (start != INDEX_NOT_FOUND)
        {
            final int end = str.lastIndexOf(close);
            if (end != INDEX_NOT_FOUND)
            {
                return str.substring(start + open.length(), end);
            }
        }
        return NULLSTR;
    }

    /**
     * Determine whether it is empty and not a blank character
     * 
     * @param str value to be judged
     * @return result
     */
    public static boolean hasText(String str)
    {
        return (str != null && !str.isEmpty() && containsText(str));
    }

    private static boolean containsText(CharSequence str)
    {
        int strLen = str.length();
        for (int i = 0; i < strLen; i++)
        {
            if (!Character.isWhitespace(str.charAt(i)))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Formatted text , {} represents placeholder <br>
     * This method simply replaces the placeholder {} with the parameter <br> in sequence
     * If you want to output {}, use \\ to escape {. If you want to output \ before {}, use the double escape character \\\\, just use <br>.
     * Example: <br>
     * Commonly used: format("this is {} for {}", "a", "b") -> this is a for b<br>
     * Escape {}: format("this is \\{} for {}", "a", "b") -> this is \{} for a<br>
     * Escape \: format("this is \\\\{} for {}", "a", "b") -> this is \a for b<br>
     * 
     * @param template Text template, the replaced part is represented by {}
     * @param params Parameter value
     * @return Formatted text
     */
    public static String format(String template, Object... params)
    {
        if (isEmpty(params) || isEmpty(template))
        {
            return template;
        }
        return StrFormatter.format(template, params);
    }

    /**
     * Whether it starts with http(s)://
     * 
     * @param link link
     * @return result
     */
    public static boolean ishttp(String link)
    {
        return StringUtils.startsWithAny(link, Constants.HTTP, Constants.HTTPS);
    }

    /**
     * Convert string to set
     * 
     * @param str string
     * @param sep delimiter
     * @return set collection
     */
    public static final Set<String> str2Set(String str, String sep)
    {
        return new HashSet<String>(str2List(str, sep, true, false));
    }

    /**
     * Convert string to list
     * 
     * @param str string
     * @param sep delimiter
     * @return list collection
     */
    public static final List<String> str2List(String str, String sep)
    {
        return str2List(str, sep, true, false);
    }

    /**
     * Convert string to list
     * 
     * @param str string
     * @param sep delimiter
     * @param filterBlank Filter pure whitespace
     * @param trim Remove leading and trailing whitespace
     * @return list collection
     */
    public static final List<String> str2List(String str, String sep, boolean filterBlank, boolean trim)
    {
        List<String> list = new ArrayList<String>();
        if (StringUtils.isEmpty(str))
        {
            return list;
        }

        // Filter blank strings
        if (filterBlank && StringUtils.isBlank(str))
        {
            return list;
        }
        String[] split = str.split(sep);
        for (String string : split)
        {
            if (filterBlank && StringUtils.isBlank(string))
            {
                continue;
            }
            if (trim)
            {
                string = string.trim();
            }
            list.add(string);
        }

        return list;
    }

    /**
     * Check if substring exists
     *
     * @param seq String to check
     * @param searchSeq string to find
     * @return result
     */
    public static boolean contains(final CharSequence seq, final CharSequence searchSeq)
    {
        return Strings.CS.contains(seq, searchSeq);
    }

    /**
     * Determine whether the given collection list contains the array array Determine whether the given array array contains the given element value
     *
     * @param collection given set
     * @param array given array
     * @return result
     */
    public static boolean containsAny(Collection<String> collection, String... array)
    {
        if (isEmpty(collection) || isEmpty(array))
        {
            return false;
        }
        else
        {
            for (String str : array)
            {
                if (collection.contains(str))
                {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * Determines whether any element in the given array is contained.
     *
     * @param cs The string to be judged
     * @param searchCharSequences Array to be judged
     * @return result
     */
    public static boolean containsAny(final CharSequence cs, final CharSequence... searchCharSequences)
    {
        return Strings.CS.containsAny(cs, searchCharSequences);
    }

    /**
     * Finds whether the specified string contains any string in the specified string list and ignores case.
     *
     * @param cs Specify string
     * @param searchCharSequences Array of strings to be checked
     * @return Whether it contains any string
     */
    public static boolean containsAnyIgnoreCase(CharSequence cs, CharSequence... searchCharSequences)
    {
        if (isEmpty(cs) || isEmpty(searchCharSequences))
        {
            return false;
        }
        for (CharSequence testStr : searchCharSequences)
        {
            if (containsIgnoreCase(cs, testStr))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if the string to be searched for is contained, ignoring case
     *
     * @param str the string to check
     * @param searchStr string to find
     * @return Returns true if the string to be searched for is included (ignoring case), or false if it is not included
     */
    public static boolean containsIgnoreCase(final CharSequence str, final CharSequence searchStr)
    {
        return Strings.CI.contains(str, searchStr);
    }

    /**
     * Check if a string starts with any prefix
     *
     * @param sequence the string to check
     * @param searchStrings Case-sensitive array of string prefixes
     * @return result
     */
    public static boolean startsWithAny(final CharSequence sequence, final CharSequence... searchStrings)
    {
        return Strings.CS.startsWithAny(sequence, searchStrings);
    }

    /**
     * Checks case-insensitively whether a string begins with the specified prefix.
     *
     * @param str The string to be checked
     * @param prefix to look for
     * @return result
     */
    public static boolean startsWithIgnoreCase(final CharSequence str, final CharSequence prefix)
    {
        return Strings.CI.startsWith(str, prefix);
    }

    /**
     * Compare two strings to see if they are the same
     *
     * @param cs1 first string
     * @param cs2 second string
     * @return true if the character sequences are equal; otherwise false
     */
    public static boolean equals(final CharSequence cs1, final CharSequence cs2)
    {
        return Strings.CS.equals(cs1, cs2);
    }

    /**
     * Replace all matching characters in a string
     *
     * @param text Text to search and replace
     * @param searchString String to search for
     * @param replacement  string to replace
     * @return Process all replaced text
     */
    public static String replace(final String text, final String searchString, final String replacement)
    {
        return Strings.CS.replace(text, searchString, replacement);
    }

    /**
     * Remove the substring only if it is at the end of the source string, otherwise return the source string.
     * @param str Source string to search for
     * @param remove String to search for and remove
     * @return the source string without the matching suffix, or the unchanged source string
     */
    public static String removeEnd(final String str, final String remove)
    {
        return Strings.CS.removeEnd(str, remove);
    }

    /**
     * Find the index of the first occurrence of a string
     *
     * @param seq the string to check
     * @param searchSeq string to find
     * @return the index of the first occurrence, or -1 if no match is found
     */
    public static int indexOf(final CharSequence seq, final CharSequence searchSeq)
    {
        return Strings.CS.indexOf(seq, searchSeq);
    }

    /**
     * Checks whether a string ends with a specified suffix
     *
     * @param str Characters to check
     * @param suffix suffix to check
     * @return true if the string ends with the supplied suffix; otherwise false
     */
    public static boolean endsWith(final CharSequence str, final CharSequence suffix)
    {
        return Strings.CS.endsWith(str, suffix);
    }

    /**
     * Compares the given string to an array
     *
     * @param string the string to compare
     * @param searchStrings string array
     * @return true if the string equals any supplied value using case-sensitive comparison
     */
    public static boolean equalsAny(final CharSequence string, final CharSequence... searchStrings)
    {
        return Strings.CS.equalsAny(string, searchStrings);
    }

    /**
     * Checks whether a string ends with any of the provided case-sensitive suffixes.
     *
     * @param sequence the string to check
     * @param searchStrings Array of case-sensitive strings to find
     * @return true if the sequence ends with any supplied case-sensitive suffix
     */
    public static boolean endsWithAny(final CharSequence sequence, final CharSequence... searchStrings)
    {
        return Strings.CS.endsWithAny(sequence, searchStrings);
    }

    /**
     * Checks case-insensitively whether a sequence of characters ends with a specified suffix
     *
     * @param str character sequence to check
     * @param suffix suffix to look for
     * @return true if the suffix matches ignoring case, or both values are null
     */
    public static boolean endsWithIgnoreCase(final CharSequence str, final CharSequence suffix)
    {
        return Strings.CI.endsWith(str, suffix);
    }

    /**
     * Find the string , within the specified range, ignoring case
     *
     * @param str the string to check
     * @param searchStr string to find
     * @return SearchStringoffirstindex，If not foundtoMatchitemreturn  -1
     */
    public static int indexOfIgnoreCase(final CharSequence str, final CharSequence searchStr)
    {
        return Strings.CI.indexOf(str, searchStr);
    }

    /**
     * Compares given {@code string} to a CharSequences vararg of {@code searchStrings},
     * returning {@code true} if the {@code string} is equal to any of the {@code searchStrings}, ignoring case.
     *
     * @param string to compare, may be {@code null}.
     * @param searchStrings a vararg of strings, may be {@code null}.
     * @return {@code true} if the string is equal (case-insensitive) to any other element of {@code searchStrings};
     */
    public static boolean equalsAnyIgnoreCase(final CharSequence string, final CharSequence... searchStrings)
    {
        return Strings.CI.equalsAny(string, searchStrings);
    }

    /**
     * Camel case to underline naming
     */
    public static String toUnderScoreCase(String str)
    {
        if (str == null)
        {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        // Whether the leading character is capitalized
        boolean preCharIsUpperCase = true;
        // Whether the current character is uppercase or not
        boolean curreCharIsUpperCase = true;
        // Whether the next character is capitalized
        boolean nexteCharIsUpperCase = true;
        for (int i = 0; i < str.length(); i++)
        {
            char c = str.charAt(i);
            if (i > 0)
            {
                preCharIsUpperCase = Character.isUpperCase(str.charAt(i - 1));
            }
            else
            {
                preCharIsUpperCase = false;
            }

            curreCharIsUpperCase = Character.isUpperCase(c);

            if (i < (str.length() - 1))
            {
                nexteCharIsUpperCase = Character.isUpperCase(str.charAt(i + 1));
            }

            if (preCharIsUpperCase && curreCharIsUpperCase && !nexteCharIsUpperCase)
            {
                sb.append(SEPARATOR);
            }
            else if ((i != 0 && !preCharIsUpperCase) && curreCharIsUpperCase)
            {
                sb.append(SEPARATOR);
            }
            sb.append(Character.toLowerCase(c));
        }

        return sb.toString();
    }

    /**
     * Does it contain a string
     * 
     * @param str Validation string
     * @param strs string group
     * @return Contains return true
     */
    public static boolean inStringIgnoreCase(String str, String... strs)
    {
        if (str != null && strs != null)
        {
            for (String s : strs)
            {
                if (str.equalsIgnoreCase(trim(s)))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Delete the last string
     *
     * @param str input string
     * @param spit What type does it end with?
     * @return The extracted substring
     */
    public static String lastStringDel(String str, String spit)
    {
        if (!StringUtils.isEmpty(str) && str.endsWith(spit))
        {
            return str.subSequence(0, str.length() - 1).toString();
        }
        return str;
    }

    /**
     * Converts an underscore-capitalized string to camelCase. If the underscore-capitalized string before conversion is empty, an empty string is returned. For example: HELLO_WORLD->HelloWorld
     * 
     * @param name String named with underscore capitalization before conversion
     * @return Converted camelCase named string
     */
    public static String convertToCamelCase(String name)
    {
        StringBuilder result = new StringBuilder();
        // quick check
        if (name == null || name.isEmpty())
        {
            // No need to convert
            return "";
        }
        else if (!name.contains("_"))
        {
            // No underscores, only capitalize the first letter
            return name.substring(0, 1).toUpperCase() + name.substring(1);
        }
        // Split the original string with underscores
        String[] camels = name.split("_");
        for (String camel : camels)
        {
            // Skip the leading and trailing underscores or double underscores in the original string
            if (camel.isEmpty())
            {
                continue;
            }
            // Capitalize first letter
            result.append(camel.substring(0, 1).toUpperCase());
            result.append(camel.substring(1).toLowerCase());
        }
        return result.toString();
    }

    /**
     * camel case nomenclature
     * For example: user_name->userName
     */
    public static String toCamelCase(String s)
    {
        if (s == null)
        {
            return null;
        }
        if (s.indexOf(SEPARATOR) == -1)
        {
            return s;
        }
        s = s.toLowerCase();
        StringBuilder sb = new StringBuilder(s.length());
        boolean upperCase = false;
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);

            if (c == SEPARATOR)
            {
                upperCase = true;
            }
            else if (upperCase)
            {
                sb.append(Character.toUpperCase(c));
                upperCase = false;
            }
            else
            {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Finds whether the specified string matches any string in the specified string list
     * 
     * @param str Specify string
     * @param strs Array of strings to be checked
     * @return Does it match
     */
    public static boolean matches(String str, List<String> strs)
    {
        if (isEmpty(str) || isEmpty(strs))
        {
            return false;
        }
        for (String pattern : strs)
        {
            if (isMatch(pattern, str))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Determine whether the URL matches the configured rule.
     * ? matches a single character.
     * * matches a string within one path segment and cannot cross path separators.
     * ** represents any layer path ;
     * 
     * @param pattern Matching rules
     * @param url Need matching url
     * @return
     */
    public static boolean isMatch(String pattern, String url)
    {
        AntPathMatcher matcher = new AntPathMatcher();
        return matcher.match(pattern, url);
    }

    @SuppressWarnings("unchecked")
    public static <T> T cast(Object obj)
    {
        return (T) obj;
    }

    /**
     * The left side of the number is padded with 0 to make it reach the specified length. Note that if the number is converted into a string and the length is greater than size, only the last size characters will be retained.
     * 
     * @param num digital object
     * @param size String specified length
     * @return Returns the string format of a number with the specified length.
     */
    public static final String padl(final Number num, final int size)
    {
        return padl(num.toString(), size, '0');
    }

    /**
     * String left padding. If the length of the original string s is greater than size, only the last size characters are retained.
     * 
     * @param s raw string
     * @param size String specified length
     * @param c Character used for completion
     * @return A string of the specified length, obtained by left-padding or truncating the original string
     */
    public static final String padl(final String s, final int size, final char c)
    {
        final StringBuilder sb = new StringBuilder(size);
        if (s != null)
        {
            final int len = s.length();
            if (s.length() <= size)
            {
                for (int i = size - len; i > 0; i--)
                {
                    sb.append(c);
                }
                sb.append(s);
            }
            else
            {
                return s.substring(len - size, len);
            }
        }
        else
        {
            for (int i = size; i > 0; i--)
            {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
