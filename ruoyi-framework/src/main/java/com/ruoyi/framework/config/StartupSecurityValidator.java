package com.ruoyi.framework.config;

import java.util.Locale;
import java.util.Set;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Prevents the application from starting with repository-level placeholder
 * credentials. Secrets should come from the process environment or a local
 * secrets file that is excluded from version control.
 */
@Component
public class StartupSecurityValidator
{
    private static final int MIN_TOKEN_SECRET_LENGTH = 32;

    private static final Set<String> PLACEHOLDER_CREDENTIALS = Set.of(
        "changeme", "change-me", "change_me", "password", "password123",
        "123456", "12345678", "admin", "admin123", "ruoyi", "ruoyi123",
        "minioadmin", "secret", "your-secret-here", "your-password-here");

    @Value("${token.secret:}")
    private String tokenSecret;

    @Value("${file-storage.type:local}")
    private String storageType;

    @Value("${file-storage.minio.access-key:}")
    private String minioAccessKey;

    @Value("${file-storage.minio.secret-key:}")
    private String minioSecretKey;

    @Value("${spring.datasource.druid.master.password:}")
    private String databasePassword;

    @Value("${spring.datasource.druid.statViewServlet.login-password:}")
    private String druidPassword;

    @PostConstruct
    public void validate()
    {
        requireLength(tokenSecret, MIN_TOKEN_SECRET_LENGTH,
            "TOKEN_SECRET must be provided and contain at least 32 characters");
        requirePresent(databasePassword, "MYSQL_PASSWORD must be provided");
        requirePresent(druidPassword, "DRUID_LOGIN_PASSWORD must be provided");

        if ("minio".equalsIgnoreCase(storageType))
        {
            requirePresent(minioAccessKey, "MINIO_ACCESS_KEY must be provided when file-storage.type=minio");
            requirePresent(minioSecretKey, "MINIO_SECRET_KEY must be provided when file-storage.type=minio");
        }
    }

    private void requirePresent(String value, String message)
    {
        if (value == null || value.isBlank() || isPlaceholder(value))
        {
            throw new IllegalStateException(message);
        }
    }

    private boolean isPlaceholder(String value)
    {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return PLACEHOLDER_CREDENTIALS.contains(normalized)
            || normalized.startsWith("replace-with-")
            || normalized.startsWith("replace_with_")
            || normalized.startsWith("?set ")
            || normalized.contains("${");
    }

    private void requireLength(String value, int minimum, String message)
    {
        requirePresent(value, message);
        if (value.trim().length() < minimum)
        {
            throw new IllegalStateException(message);
        }
    }
}
