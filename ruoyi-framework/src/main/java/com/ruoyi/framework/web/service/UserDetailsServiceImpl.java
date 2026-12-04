package com.ruoyi.framework.web.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysUserService;

/**
 * User authentication processing
 *
 * @author ruoyi
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService
{
    private static final Logger log = LoggerFactory.getLogger(UserDetailsServiceImpl.class);

    @Autowired
    private ISysUserService userService;
    
    @Autowired
    private SysPasswordService passwordService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private SessionSecurityService sessionSecurity;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException
    {
        String policyEpoch = sessionSecurity.capturePolicyEpoch();
        SysUser lookup = userService.selectUserByUserName(username);
        if (lookup == null) throw new ServiceException(MessageUtils.message("user.not.exists"));
        String userEpoch = sessionSecurity.captureUserEpoch(lookup.getUserId());
        SysUser user = userService.selectUserById(lookup.getUserId());
        SysUser revalidatedLookup = userService.selectUserByUserName(username);
        if (user != null && (revalidatedLookup == null || !lookup.getUserId().equals(revalidatedLookup.getUserId()))) user = null;
        if (StringUtils.isNull(user))
        {
            log.info("Login user {} does not exist", username);
            throw new ServiceException(MessageUtils.message("user.not.exists"));
        }
        else if (UserStatus.DELETED.getCode().equals(user.getDelFlag()))
        {
            log.info("Login user {} has been deleted", username);
            throw new ServiceException(MessageUtils.message("user.password.delete"));
        }
        else if (UserStatus.DISABLE.getCode().equals(user.getStatus()))
        {
            log.info("Login user {} is disabled", username);
            throw new ServiceException(MessageUtils.message("user.blocked"));
        }

        passwordService.validate(user);

        return createLoginUser(user, userEpoch, policyEpoch);
    }

    public UserDetails createLoginUser(SysUser user)
    {
        return loadUserByUsername(user.getUserName());
    }

    private LoginUser createLoginUser(SysUser user, String userEpoch, String policyEpoch)
    {
        LoginUser login = new LoginUser(user.getUserId(), user.getDeptId(), user, permissionService.getMenuPermission(user));
        login.setSecurityUserEpoch(userEpoch);
        login.setSecurityPolicyEpoch(policyEpoch);
        return login;
    }
}
