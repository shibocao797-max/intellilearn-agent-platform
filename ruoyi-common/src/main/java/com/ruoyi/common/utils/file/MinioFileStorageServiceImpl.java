package com.ruoyi.common.utils.file;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import jakarta.servlet.http.HttpServletResponse;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import com.ruoyi.common.utils.uuid.Seq;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;

/**
 * MinIO object storage implementation - store files to MinIO and return directly accessible HTTP URL
 *
 * @author edu-agent
 */
public class MinioFileStorageServiceImpl implements FileStorageService
{
    private static final Logger log = LoggerFactory.getLogger(MinioFileStorageServiceImpl.class);

    /** MinIO client */
    private final MinioClient minioClient;

    /** bucket name */
    private final String bucket;

    /** MinIO service endpoint (used to construct return URL) */
    private final String endpoint;

    /** Object prefix that allows anonymous reading, only for browser previews compatible with AI generated media */
    private final String publicReadPrefix;

    /**
     * Construct the MinIO storage service, initialize the client and ensure that the bucket exists
     */
    public MinioFileStorageServiceImpl(String endpoint, String accessKey, String secretKey, String bucket,
                                       String publicReadPrefix)
    {
        this.endpoint = endpoint;
        this.bucket = bucket;
        this.publicReadPrefix = normalizePath(publicReadPrefix, "ai-generated");
        assertPublicPrefixDoesNotExposePrivateAttachments(this.publicReadPrefix);
        this.minioClient = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        // Check and create bucket on startup
        ensureBucket();
    }

    /**
     * Make sure the bucket exists, create it if it does not exist
     */
    private void ensureBucket()
    {
        try
        {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists)
            {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("MinIO bucket [{}] created", bucket);
            }
            else
            {
                log.info("MinIO bucket [{}] already exists", bucket);
            }
            // Only the AI generated media prefix is open, chat attachments must not be read through the anonymous URL.
            // The remaining objects are kept private by default to avoid exposing the entire user resource bucket to the public network.
            minioClient.setBucketPolicy(
                SetBucketPolicyArgs.builder().bucket(bucket)
                    .config(buildBucketPolicy(bucket, publicReadPrefix)).build());
        }
        catch (Exception e)
        {
            log.error("Failed to initialize MinIO bucket: {}", e.getMessage(), e);
        }
    }

    @Override
    public String upload(String baseDir, MultipartFile file, String[] allowedExtension) throws Exception
    {
        return upload(baseDir, file, allowedExtension, false);
    }

    @Override
    public String upload(String baseDir, MultipartFile file, String[] allowedExtension, boolean useCustomNaming) throws Exception
    {
        // Verify file extension (reuse existing verification logic)
        FileUploadUtils.assertAllowed(file, allowedExtension);

        // Generate file names (reuse existing naming strategy)
        String fileName = useCustomNaming ? uuidFilename(file) : extractFilename(file);

        // Strip the local profile prefix (such as D:/ruoyi/uploadPath) and get the clean MinIO object prefix
        // Local baseDir is D:/ruoyi/uploadPath/avatar, MinIO only needs avatar
        String profile = com.ruoyi.common.config.RuoYiConfig.getProfile();
        String cleanBaseDir = baseDir;
        if (profile != null && !profile.isEmpty() && baseDir.startsWith(profile))
        {
            cleanBaseDir = baseDir.substring(profile.length());
            // Remove the / or \ at the beginning
            while (cleanBaseDir.startsWith("/") || cleanBaseDir.startsWith("\\"))
            {
                cleanBaseDir = cleanBaseDir.substring(1);
            }
        }

        // Object path in MinIO: cleanBaseDir/ date / file name
        String objectName = cleanBaseDir + "/" + fileName;

        // Upload to MinIO
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .contentType(Objects.requireNonNullElse(file.getContentType(), MediaType.APPLICATION_OCTET_STREAM_VALUE))
                .stream(file.getInputStream(), file.getSize(), -1)
                .build());

        // Return to complete HTTP URL
        return endpoint + "/" + bucket + "/" + objectName;
    }

    static String buildBucketPolicy(String bucket, String publicReadPrefix)
    {
        String normalizedPublicPrefix = normalizePath(publicReadPrefix, "ai-generated");
        assertPublicPrefixDoesNotExposePrivateAttachments(normalizedPublicPrefix);
        JSONArray statements = new JSONArray();
        statements.add(new JSONObject(Map.of(
                "Effect", "Allow",
                "Principal", Map.of("AWS", List.of("*")),
                "Action", List.of("s3:GetObject"),
                "Resource", List.of("arn:aws:s3:::" + bucket + "/" + normalizedPublicPrefix + "/*"))));

        JSONObject policy = new JSONObject();
        policy.put("Version", "2012-10-17");
        policy.put("Statement", statements);
        return policy.toJSONString();
    }

    private static void assertPublicPrefixDoesNotExposePrivateAttachments(String publicPrefix)
    {
        String privatePrefix = "edu-chat/private";
        if ("edu-chat".equals(publicPrefix) || privatePrefix.equals(publicPrefix)
                || publicPrefix.startsWith(privatePrefix + "/"))
        {
            throw new IllegalArgumentException(
                    "MinIO public-read-prefix must not expose private chat attachments");
        }
    }

    @Override
    public String uploadBytes(String baseDir, String fileName, byte[] content, String contentType) throws Exception
    {
        if (content == null || content.length == 0)
        {
            throw new IllegalArgumentException("Upload content is required");
        }
        String cleanBaseDir = normalizePath(baseDir, "ai-generated");
        String cleanFileName = normalizePath(fileName, IdUtils.fastSimpleUUID() + extensionOf(contentType));
        String objectName = cleanBaseDir + "/" + cleanFileName;

        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(content))
        {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .contentType(Objects.requireNonNullElse(contentType, MediaType.APPLICATION_OCTET_STREAM_VALUE))
                    .stream(inputStream, content.length, -1)
                    .build());
        }
        return endpoint + "/" + bucket + "/" + objectName;
    }

    @Override
    public boolean delete(String filePath)
    {
        try
        {
            String objectName = parseObjectName(filePath);
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .build());
            return true;
        }
        catch (Exception e)
        {
            log.error("Failed to delete MinIO file: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public void download(String filePath, HttpServletResponse response) throws Exception
    {
        String objectName = parseObjectName(filePath);
        try (InputStream stream = minioClient.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .build()))
        {
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            FileUtils.setAttachmentResponseHeader(response, FileUtils.getName(filePath));
            byte[] buf = new byte[8192];
            int bytesRead;
            while ((bytesRead = stream.read(buf)) != -1)
            {
                response.getOutputStream().write(buf, 0, bytesRead);
            }
        }
    }

    /**
     * Parse object path from complete MinIO URL
     * URL Format: http://endpoint/bucket/baseDir/date/filename.jpg
     * → Parsed out: baseDir/date/filename.jpg
     */
    private String parseObjectName(String filePath)
    {
        // Remove endpoint prefix if present
        String path = filePath;
        if (path.startsWith("http"))
        {
            // Find the part after /bucket/
            String bucketPrefix = "/" + bucket + "/";
            int idx = path.indexOf(bucketPrefix);
            if (idx >= 0)
            {
                path = path.substring(idx + bucketPrefix.length());
            }
            else
            {
                // fallback: Try to extract from URL path
                try
                {
                    java.net.URL url = new java.net.URL(path);
                    path = url.getPath();
                    if (path.startsWith("/" + bucket + "/"))
                    {
                        path = path.substring(bucket.length() + 2);
                    }
                    else if (path.startsWith("/"))
                    {
                        path = path.substring(1);
                    }
                }
                catch (Exception e)
                {
                    log.warn("Cannot parse MinIO URL: {}", filePath);
                }
            }
        }
        else if (path.startsWith("/"))
        {
            path = path.substring(1);
        }
        // URL decoding (processing special characters such as Chinese)
        return URLDecoder.decode(path, StandardCharsets.UTF_8);
    }

    /**
     * Generate file name: date directory + original file name + sequence + suffix (reuse FileUploadUtils logic)
     */
    private String extractFilename(MultipartFile file)
    {
        String extension = FileUploadUtils.getExtension(file);
        String baseName = org.apache.commons.io.FilenameUtils.getBaseName(file.getOriginalFilename());
        return DateUtils.datePath() + "/" + baseName + "_" + Seq.getId(Seq.uploadSeqType) + "." + extension;
    }

    /**
     * Generate UUID file name (reuse FileUploadUtils logic)
     */
    private String uuidFilename(MultipartFile file)
    {
        String extension = FileUploadUtils.getExtension(file);
        return DateUtils.datePath() + "/" + IdUtils.fastSimpleUUID() + "." + extension;
    }

    private static String normalizePath(String value, String fallback)
    {
        String path = value == null || value.isBlank() ? fallback : value.trim();
        path = path.replace("\\", "/");
        while (path.startsWith("/"))
        {
            path = path.substring(1);
        }
        while (path.endsWith("/"))
        {
            path = path.substring(0, path.length() - 1);
        }
        if (path.contains(".."))
        {
            throw new IllegalArgumentException("Invalid file path: " + value);
        }
        return path.isBlank() ? fallback : path;
    }

    private String extensionOf(String contentType)
    {
        String extension = MimeTypeUtils.getExtension(contentType);
        return extension == null || extension.isBlank() ? ".bin" : "." + extension;
    }
}
