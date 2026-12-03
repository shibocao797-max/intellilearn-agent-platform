package com.ruoyi.common.utils;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.PatternMatchUtils;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserType;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;

/**
 * Security service tools
 * 
 * @author ruoyi
 */
public class SecurityUtils
{

    /**
     * User ID
     **/
    public static Long getUserId()
    {
        try
        {
            return getLoginUser().getUserId();
        }
        catch (Exception e)
        {
            throw new ServiceException("Failed to retrieve user ID", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * Get department ID
     **/
    public static Long getDeptId()
    {
        try
        {
            return getLoginUser().getDeptId();
        }
        catch (Exception e)
        {
            throw new ServiceException("Failed to retrieve department ID", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * Get user account
     **/
    public static String getUsername()
    {
        try
        {
            return getLoginUser().getUsername();
        }
        catch (Exception e)
        {
            throw new ServiceException("Failed to retrieve user account", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * Get user
     **/
    public static LoginUser getLoginUser()
    {
        try
        {
            return (LoginUser) getAuthentication().getPrincipal();
        }
        catch (Exception e)
        {
            throw new ServiceException("Failed to retrieve user information", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * Get Authentication
     */
    public static Authentication getAuthentication()
    {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * Generate BCryptPasswordEncoder password
     *
     * @param password Password
     * @return encrypted string
     */
    public static String encryptPassword(String password)
    {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.encode(password);
    }

    /**
     * Determine whether the password is the same
     *
     * @param rawPassword real password
     * @param encodedPassword Encoded password
     * @return result
     */
    public static boolean matchesPassword(String rawPassword, String encodedPassword)
    {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    /**
     * Whether it is an administrator (based on userType, userId==1 is used as a guarantee)
     *
     * @return result
     */
    public static boolean isAdmin()
    {
        LoginUser loginUser = getLoginUser();
        return loginUser != null && (UserType.isAdmin(loginUser.getUser().getUserType()) || isAdmin(loginUser.getUserId()));
    }

    /**
     * Is it an administrator?
     * 
     * @param userId User ID
     * @return result
     */
    public static boolean isAdmin(Long userId)
    {
        return userId != null && 1L == userId;
    }

    /**
     * Verify whether the user has certain permissions
     * 
     * @param permission permission string
     * @return Whether the user has certain permissions
     */
    public static boolean hasPermi(String permission)
    {
        return hasPermi(getLoginUser().getPermissions(), permission);
    }

    /**
     * Determine whether permissions are included
     * 
     * @param authorities Permission list
     * @param permission permission string
     * @return Whether the user has certain permissions
     */
    public static boolean hasPermi(Collection<String> authorities, String permission)
    {
        return authorities.stream().filter(StringUtils::hasText)
                .anyMatch(x -> Constants.ALL_PERMISSION.equals(x) || PatternMatchUtils.simpleMatch(x, permission));
    }

    /**
     * Verify that a user has a role
     * 
     * @param role Role ID
     * @return Whether the user has a certain role
     */
    public static boolean hasRole(String role)
    {
        List<SysRole> roleList = getLoginUser().getUser().getRoles();
        Collection<String> roles = roleList.stream().map(SysRole::getRoleKey).collect(Collectors.toSet());
        return hasRole(roles, role);
    }

    /**
     * Determine whether a role is included
     * 
     * @param roles role list
     * @param role role
     * @return Whether the user has certain role permissions
     */
    public static boolean hasRole(Collection<String> roles, String role)
    {
        return roles.stream().filter(StringUtils::hasText)
                .anyMatch(x -> Constants.SUPER_ADMIN.equals(x) || PatternMatchUtils.simpleMatch(x, role));
    }

}
