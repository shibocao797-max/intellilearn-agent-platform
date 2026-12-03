package com.ruoyi.framework.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.ruoyi.common.utils.file.FileStorageService;
import com.ruoyi.common.utils.file.LocalFileStorageServiceImpl;

/**
 * File storage configuration - assemble the corresponding storage implementation according to the file-storage.type condition
 * <p>
 * type=local (default): Use LocalFileStorageServiceImpl, local disk storage
 * type=minio: Use MinioFileStorageServiceImpl, MinIO object storage
 * <p>
 * MinIO detection changed from @ConditionalOnClass to Bean in method Class.forName(),
 * Bypass the OnClassCondition class loading delegate exception problem (SB 4.x) under Spring Boot DevTools RestartClassLoader.
 *
 * @author edu-agent
 */
@Configuration
public class FileStorageConfig
{
    private static final Logger log = LoggerFactory.getLogger(FileStorageConfig.class);

    /**
     * MinIO Storage - Only assembled when file-storage.type=minio
     * <p>
     * Use Class.forName instead of @ConditionalOnClass in the method to check whether MinIO SDK is available.
     * Because the class loading delegation path of OnClassCondition under SB 4.x + DevTools RestartClassLoader is abnormal,
     * It will cause io.minio.MinioClient to detect " and " to skip this Bean.
     * Class.forName follows the standard class loading delegation chain and is not affected by this problem.
     */
    @Bean
    @ConditionalOnProperty(name = "file-storage.type", havingValue = "minio")
    public FileStorageService minioFileStorageService(
            @Value("${file-storage.minio.endpoint}") String endpoint,
            @Value("${file-storage.minio.access-key}") String accessKey,
            @Value("${file-storage.minio.secret-key}") String secretKey,
            @Value("${file-storage.minio.bucket}") String bucket,
            @Value("${file-storage.minio.public-read-prefix:ai-generated}") String publicReadPrefix)
    {
        try
        {
            // Detect whether MinIO SDK is in classpath at runtime - follow the normal class loading delegation chain
            Class.forName("io.minio.MinioClient");
            // The fully qualified name refers to MinioFileStorageServiceImpl to avoid directly import triggering class loading.
            return new com.ruoyi.common.utils.file.MinioFileStorageServiceImpl(endpoint, accessKey, secretKey, bucket, publicReadPrefix);
        }
        catch (ClassNotFoundException e)
        {
            // MinIO SDK is not in classpath - downgrade to local storage
            log.warn("========================================");
            log.warn("file-storage.type=minio is configured, but the MinIO SDK is not on the classpath");
            log.warn("Falling back to local disk storage (LocalFileStorage)");
            log.warn("To use MinIO, ensure that:");
            log.warn("  1. pom.xml includes the io.minio:minio dependency");
            log.warn("  2. Maven dependencies have been reloaded in the IDE (Reload Maven Project)");
            log.warn("========================================");
            return new LocalFileStorageServiceImpl();
        }
    }

    /**
     * Local storage - assembled when type=local (also the default value when the type attribute is missing)
     * <p>
     * matchIfMissing=true ensures that local storage is used by default when file-storage.type is not configured.
     * The conditions of minioFileStorageService are mutually exclusive, and two Bean will not be activated at the same time.
     */
    @Bean
    @ConditionalOnProperty(name = "file-storage.type", havingValue = "local", matchIfMissing = true)
    public FileStorageService localFileStorageService()
    {
        log.info("Using local disk storage (LocalFileStorage)");
        return new LocalFileStorageServiceImpl();
    }
}
