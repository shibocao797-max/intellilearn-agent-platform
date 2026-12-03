package com.ruoyi.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Read project related configuration
 * 
 * @author ruoyi
 */
@Component
@ConfigurationProperties(prefix = "ruoyi")
public class RuoYiConfig
{
    /** Project name */
    private String name;

    /** version */
    private String version;

    /** Copyright year */
    private String copyrightYear;

    /** Upload path */
    private static String profile;

    /** Get address switch */
    private static boolean addressEnabled;

    /** Verification code type */
    private static String captchaType;

    /** File storage type local / minio */
    private static String storageType;

    /** MinIO endpoint */
    private static String minioEndpoint;

    /** MinIO access key */
    private static String minioAccessKey;

    /** MinIO secret key */
    private static String minioSecretKey;

    /** MinIO bucket */
    private static String minioBucket;

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getVersion()
    {
        return version;
    }

    public void setVersion(String version)
    {
        this.version = version;
    }

    public String getCopyrightYear()
    {
        return copyrightYear;
    }

    public void setCopyrightYear(String copyrightYear)
    {
        this.copyrightYear = copyrightYear;
    }

    public static String getProfile()
    {
        return profile;
    }

    public void setProfile(String profile)
    {
        RuoYiConfig.profile = profile;
    }

    public static boolean isAddressEnabled()
    {
        return addressEnabled;
    }

    public void setAddressEnabled(boolean addressEnabled)
    {
        RuoYiConfig.addressEnabled = addressEnabled;
    }

    public static String getCaptchaType() {
        return captchaType;
    }

    public void setCaptchaType(String captchaType) {
        RuoYiConfig.captchaType = captchaType;
    }

    public static String getStorageType() {
        return storageType;
    }

    @Value("${file-storage.type:local}")
    public void setStorageType(String storageType) {
        RuoYiConfig.storageType = storageType;
    }

    public static String getMinioEndpoint() {
        return minioEndpoint;
    }

    @Value("${file-storage.minio.endpoint:}")
    public void setMinioEndpoint(String minioEndpoint) {
        RuoYiConfig.minioEndpoint = minioEndpoint;
    }

    public static String getMinioAccessKey() {
        return minioAccessKey;
    }

    @Value("${file-storage.minio.access-key:}")
    public void setMinioAccessKey(String minioAccessKey) {
        RuoYiConfig.minioAccessKey = minioAccessKey;
    }

    public static String getMinioSecretKey() {
        return minioSecretKey;
    }

    @Value("${file-storage.minio.secret-key:}")
    public void setMinioSecretKey(String minioSecretKey) {
        RuoYiConfig.minioSecretKey = minioSecretKey;
    }

    public static String getMinioBucket() {
        return minioBucket;
    }

    @Value("${file-storage.minio.bucket:}")
    public void setMinioBucket(String minioBucket) {
        RuoYiConfig.minioBucket = minioBucket;
    }

    /**
     * Get the import upload path
     */
    public static String getImportPath()
    {
        return getProfile() + "/import";
    }

    /**
     * Get the avatar upload path
     */
    public static String getAvatarPath()
    {
        return getProfile() + "/avatar";
    }

    /**
     * Get download path
     */
    public static String getDownloadPath()
    {
        return getProfile() + "/download/";
    }

    /**
     * Get upload path
     */
    public static String getUploadPath()
    {
        return getProfile() + "/upload";
    }
}
