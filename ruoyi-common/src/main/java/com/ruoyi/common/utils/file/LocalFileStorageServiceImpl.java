package com.ruoyi.common.utils.file;

import java.io.File;
import java.io.FileOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.utils.uuid.IdUtils;

/**
 * Local disk file storage implementation - encapsulate the existing FileUploadUtils / FileUtils logic, and the behavior is exactly the same as before the transformation
 *
 * @author edu-agent
 */
public class LocalFileStorageServiceImpl implements FileStorageService
{
    @Override
    public String upload(String baseDir, MultipartFile file, String[] allowedExtension) throws Exception
    {
        return FileUploadUtils.upload(baseDir, file, allowedExtension, false);
    }

    @Override
    public String upload(String baseDir, MultipartFile file, String[] allowedExtension, boolean useCustomNaming) throws Exception
    {
        return FileUploadUtils.upload(baseDir, file, allowedExtension, useCustomNaming);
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

        File rootDir = new File(RuoYiConfig.getProfile(), cleanBaseDir).getCanonicalFile();
        File targetFile = new File(rootDir, cleanFileName).getCanonicalFile();
        if (!targetFile.getPath().startsWith(rootDir.getPath()))
        {
            throw new IllegalArgumentException("Invalid file path: " + fileName);
        }
        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists())
        {
            parent.mkdirs();
        }
        try (FileOutputStream fos = new FileOutputStream(targetFile))
        {
            fos.write(content);
        }
        return Constants.RESOURCE_PREFIX + "/" + cleanBaseDir + "/" + cleanFileName.replace("\\", "/");
    }

    @Override
    public boolean delete(String filePath)
    {
        try
        {
            return FileUtils.deleteFile(resolveLocalPath(filePath).getPath());
        }
        catch (Exception e)
        {
            return false;
        }
    }

    @Override
    public void download(String filePath, HttpServletResponse response) throws Exception
    {
        // Universal download: If filePath starts with /profile, remove the prefix and convert it to a local absolute path
        String localPath = resolveLocalPath(filePath).getPath();
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        FileUtils.setAttachmentResponseHeader(response, FileUtils.getName(filePath));
        FileUtils.writeBytes(localPath, response.getOutputStream());
    }

    private File resolveLocalPath(String filePath) throws java.io.IOException
    {
        if (filePath == null || filePath.isBlank())
        {
            throw new IllegalArgumentException("File path is required");
        }
        String relative = filePath.startsWith("/profile")
            ? FileUtils.stripPrefix(filePath)
            : filePath;
        File root = new File(RuoYiConfig.getProfile()).getCanonicalFile();
        File target = new File(root, relative).getCanonicalFile();
        if (!target.toPath().startsWith(root.toPath()))
        {
            throw new IllegalArgumentException("Invalid file path");
        }
        return target;
    }

    private String normalizePath(String value, String fallback)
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
