package com.ruoyi.web.controller.system;

import java.util.Map;
import java.util.UUID;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.FileStorageService;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysUserService;

/**
 * Personal information business processing
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController
{
    private static final long MAX_AVATAR_SIZE = 5 * 1024 * 1024L;
    private static final long MAX_AVATAR_PIXELS = 16_000_000L;
    private static final String[] AVATAR_ALLOWED_EXTENSIONS = { "jpg", "jpeg", "png", "gif" };
    private static final String AVATAR_STORAGE_DIRECTORY = "avatar";

    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private FileStorageService fileStorageService;

    /**
     * personal information
     */
    @GetMapping
    public AjaxResult profile()
    {
        LoginUser loginUser = getLoginUser();
        SysUser user = loginUser.getUser();
        AjaxResult ajax = AjaxResult.success(user);
        ajax.put("roleGroup", userService.selectUserRoleGroup(loginUser.getUsername()));
        ajax.put("postGroup", userService.selectUserPostGroup(loginUser.getUsername()));
        return ajax;
    }

    /**
     * Modify user
     */
    @Log(title = "Personal information", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult updateProfile(@RequestBody SysUser user)
    {
        LoginUser loginUser = getLoginUser();
        SysUser currentUser = loginUser.getUser();
        currentUser.setNickName(user.getNickName());
        currentUser.setEmail(user.getEmail());
        currentUser.setPhonenumber(user.getPhonenumber());
        currentUser.setSex(user.getSex());
        if (StringUtils.isNotEmpty(user.getPhonenumber()) && !userService.checkPhoneUnique(currentUser))
        {
            return error("Cannot update user '" + loginUser.getUsername() + "': the phone number already exists");
        }
        if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(currentUser))
        {
            return error("Cannot update user '" + loginUser.getUsername() + "': the email address already exists");
        }
        if (userService.updateUserProfile(currentUser) > 0)
        {
            // Update cached user information
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("Failed to update personal information. Please contact the administrator");
    }

    /**
     * reset password
     */
    @Log(title = "Personal information", businessType = BusinessType.UPDATE)
    @PutMapping("/updatePwd")
    public AjaxResult updatePwd(@RequestBody Map<String, String> params)
    {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        LoginUser loginUser = getLoginUser();
        Long userId = loginUser.getUserId();
        SysUser user = userService.selectUserById(userId);
        String password = user.getPassword();
        if (!SecurityUtils.matchesPassword(oldPassword, password))
        {
            return error("Failed to update password: the current password is incorrect");
        }
        if (SecurityUtils.matchesPassword(newPassword, password))
        {
            return error("The new password must differ from the current password");
        }
        newPassword = SecurityUtils.encryptPassword(newPassword);
        if (userService.resetUserPwd(userId, newPassword) > 0)
        {
            // Update cached user password & password last updated time
            loginUser.getUser().setPwdUpdateDate(DateUtils.getNowDate());
            loginUser.getUser().setPassword(newPassword);
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("Failed to update password. Please contact the administrator");
    }

    /**
     * Avatar upload
     */
    @Log(title = "User avatar", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public AjaxResult avatar(@RequestParam("avatarfile") MultipartFile file) throws Exception
    {
        if (file == null || file.isEmpty())
        {
            return error("Select an avatar image to upload");
        }
        if (file.getSize() > MAX_AVATAR_SIZE)
        {
            return error("The avatar image must not exceed 5 MB");
        }
        String extension = FileUploadUtils.getExtension(file);
        if (!FileUploadUtils.isAllowedExtension(extension, AVATAR_ALLOWED_EXTENSIONS))
        {
            return error("Avatars support JPG, PNG and GIF images only");
        }

        BufferedImage image;
        try (var input = file.getInputStream())
        {
            image = ImageIO.read(input);
        }
        if (image == null)
        {
            return error("The avatar file is not a valid image");
        }
        if ((long) image.getWidth() * image.getHeight() > MAX_AVATAR_PIXELS)
        {
            return error("Avatar resolution must not exceed 16 megapixels");
        }

        byte[] safeAvatar;
        try (var output = new ByteArrayOutputStream())
        {
            if (!ImageIO.write(image, "png", output))
            {
                return error("The avatar image format cannot be processed");
            }
            safeAvatar = output.toByteArray();
        }

        LoginUser loginUser = getLoginUser();
        // The avatar can be publicly read: first decode and then transcode to PNG to eliminate SVG and disguised extension content.
        String avatar = fileStorageService.uploadBytes(
                AVATAR_STORAGE_DIRECTORY,
                "avatar-" + UUID.randomUUID() + ".png",
                safeAvatar,
                "image/png");
        if (userService.updateUserAvatar(loginUser.getUserId(), avatar))
        {
            String oldAvatar = loginUser.getUser().getAvatar();
            if (StringUtils.isNotEmpty(oldAvatar))
            {
                fileStorageService.delete(oldAvatar);
            }
            AjaxResult ajax = AjaxResult.success();
            ajax.put("imgUrl", avatar);
            loginUser.getUser().setAvatar(avatar);
            tokenService.setLoginUser(loginUser);
            return ajax;
        }
        return error("Failed to upload image. Please contact the administrator");
    }
}
