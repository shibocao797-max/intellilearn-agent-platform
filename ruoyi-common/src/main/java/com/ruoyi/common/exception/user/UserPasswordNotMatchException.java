package com.ruoyi.common.exception.user;

/**
 * The user password is incorrect or does not comply with the specification exception class
 * 
 * @author ruoyi
 */
public class UserPasswordNotMatchException extends UserException
{
    private static final long serialVersionUID = 1L;

    public UserPasswordNotMatchException()
    {
        super("user.password.not.match", null);
    }
}
