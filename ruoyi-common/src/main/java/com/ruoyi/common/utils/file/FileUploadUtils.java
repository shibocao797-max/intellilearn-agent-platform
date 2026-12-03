package com.ruoyi.common.utils.file;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import org.apache.commons.io.FilenameUtils;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.exception.file.FileNameLengthLimitExceededException;
import com.ruoyi.common.exception.file.FileSizeLimitExceededException;
import com.ruoyi.common.exception.file.InvalidExtensionException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import com.ruoyi.common.utils.uuid.Seq;

/**
 * File upload tool class
 * 
 * @author ruoyi
 */
public class FileUploadUtils
{
    /**
     * Default size 50M
     */
    public static final long DEFAULT_MAX_SIZE = 50 * 1024 * 1024L;

    /**
     * The default maximum file name length is 100
     */
    public static final int DEFAULT_FILE_NAME_LENGTH = 100;

    /**
     * Default upload address
     */
    private static String defaultBaseDir = RuoYiConfig.getProfile();

    public static void setDefaultBaseDir(String defaultBaseDir)
    {
        FileUploadUtils.defaultBaseDir = defaultBaseDir;
    }

    public static String getDefaultBaseDir()
    {
        return defaultBaseDir;
    }

    /**
     * File upload with default configuration
     *
     * @param file Uploaded files
     * @return File name
     * @throws Exception
     */
    public static final String upload(MultipartFile file) throws IOException
    {
        try
        {
            return upload(getDefaultBaseDir(), file, MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION);
        }
        catch (Exception e)
        {
            throw new IOException(e.getMessage(), e);
        }
    }

    /**
     * Upload based on file path
     *
     * @param baseDir Relative to the application's base directory
     * @param file Uploaded files
     * @return File name
     * @throws IOException
     */
    public static final String upload(String baseDir, MultipartFile file) throws IOException
    {
        try
        {
            return upload(baseDir, file, MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION);
        }
        catch (Exception e)
        {
            throw new IOException(e.getMessage(), e);
        }
    }

    /**
     * File upload
     *
     * @param baseDir Relative to the application's base directory
     * @param file Uploaded files
     * @param allowedExtension Upload file type
     * @return Returns the file name of successfully uploaded file
     * @throws FileSizeLimitExceededException If the maximum size is exceeded
     * @throws FileNameLengthLimitExceededException File name is too long
     * @throws IOException For example, when there is an error when reading or writing a file
     * @throws InvalidExtensionException File verification exception
     */
    public static final String upload(String baseDir, MultipartFile file, String[] allowedExtension)
            throws FileSizeLimitExceededException, IOException, FileNameLengthLimitExceededException,
            InvalidExtensionException
    {
        return upload(baseDir, file, allowedExtension, false);
    }
    
    /**
     * File upload
     *
     * @param baseDir Relative to the application's base directory
     * @param file Uploaded files
     * @param useCustomNaming System custom file name
     * @param allowedExtension Upload file type
     * @return Returns the file name of successfully uploaded file
     * @throws FileSizeLimitExceededException If the maximum size is exceeded
     * @throws FileNameLengthLimitExceededException File name is too long
     * @throws IOException For example, when there is an error when reading or writing a file
     * @throws InvalidExtensionException File verification exception
     */
    public static final String upload(String baseDir, MultipartFile file, String[] allowedExtension, boolean useCustomNaming)
            throws FileSizeLimitExceededException, IOException, FileNameLengthLimitExceededException,
            InvalidExtensionException
    {
        int fileNameLength = Objects.requireNonNull(file.getOriginalFilename()).length();
        if (fileNameLength > FileUploadUtils.DEFAULT_FILE_NAME_LENGTH)
        {
            throw new FileNameLengthLimitExceededException(FileUploadUtils.DEFAULT_FILE_NAME_LENGTH);
        }

        assertAllowed(file, allowedExtension);

        String fileName = useCustomNaming ? uuidFilename(file) : extractFilename(file);

        String absPath = getAbsoluteFile(baseDir, fileName).getAbsolutePath();
        file.transferTo(Paths.get(absPath));
        return getPathFileName(baseDir, fileName);
    }

    /**
     * Encoded file name ( date format directory + original file name + serial value + suffix )
     */
    public static final String extractFilename(MultipartFile file)
    {
        return StringUtils.format("{}/{}_{}.{}", DateUtils.datePath(), FilenameUtils.getBaseName(file.getOriginalFilename()), Seq.getId(Seq.uploadSeqType), getExtension(file));
    }

    /**
     * Encoding file name ( date format directory + UUID + suffix )
     */
    public static final String uuidFilename(MultipartFile file)
    {
        return StringUtils.format("{}/{}.{}", DateUtils.datePath(), IdUtils.fastSimpleUUID(), getExtension(file));
    }

    public static final File getAbsoluteFile(String uploadDir, String fileName) throws IOException
    {
        File root = resolveUploadRoot(uploadDir);
        File profile = new File(RuoYiConfig.getProfile()).getCanonicalFile();
        if (!root.toPath().startsWith(profile.toPath()))
        {
            throw new IOException("Upload directory must be inside the configured file root");
        }
        File desc = new File(root, fileName).getCanonicalFile();
        Path rootPath = root.toPath();
        if (!desc.toPath().startsWith(rootPath))
        {
            throw new IOException("Invalid file path");
        }

        if (!desc.exists())
        {
            if (!desc.getParentFile().exists())
            {
                desc.getParentFile().mkdirs();
            }
        }
        return desc;
    }

    public static final String getPathFileName(String uploadDir, String fileName) throws IOException
    {
        String profile = new File(RuoYiConfig.getProfile()).getCanonicalPath();
        String base = new File(uploadDir).getCanonicalPath();
        String currentDir;
        if (base.equals(profile))
        {
            currentDir = "";
        }
        else if (base.startsWith(profile + File.separator))
        {
            currentDir = base.substring(profile.length() + 1).replace(File.separatorChar, '/');
        }
        else
        {
            currentDir = uploadDir.replace("\\", "/");
            while (currentDir.startsWith("/"))
            {
                currentDir = currentDir.substring(1);
            }
        }
        return Constants.RESOURCE_PREFIX + "/" + (currentDir.isBlank() ? fileName : currentDir + "/" + fileName);
    }

    private static File resolveUploadRoot(String uploadDir) throws IOException
    {
        File configured = new File(uploadDir);
        if (!configured.isAbsolute())
        {
            configured = new File(RuoYiConfig.getProfile(), uploadDir);
        }
        return configured.getCanonicalFile();
    }

    /**
     * File size check
     *
     * @param file Uploaded files
     * @return
     * @throws FileSizeLimitExceededException If the maximum size is exceeded
     * @throws InvalidExtensionException
     */
    public static final void assertAllowed(MultipartFile file, String[] allowedExtension)
            throws FileSizeLimitExceededException, InvalidExtensionException
    {
        long size = file.getSize();
        if (size > DEFAULT_MAX_SIZE)
        {
            throw new FileSizeLimitExceededException(DEFAULT_MAX_SIZE / 1024 / 1024);
        }

        String fileName = file.getOriginalFilename();
        String extension = getExtension(file);
        if (allowedExtension != null && !isAllowedExtension(extension, allowedExtension))
        {
            if (allowedExtension == MimeTypeUtils.IMAGE_EXTENSION)
            {
                throw new InvalidExtensionException.InvalidImageExtensionException(allowedExtension, extension,
                        fileName);
            }
            else if (allowedExtension == MimeTypeUtils.FLASH_EXTENSION)
            {
                throw new InvalidExtensionException.InvalidFlashExtensionException(allowedExtension, extension,
                        fileName);
            }
            else if (allowedExtension == MimeTypeUtils.MEDIA_EXTENSION)
            {
                throw new InvalidExtensionException.InvalidMediaExtensionException(allowedExtension, extension,
                        fileName);
            }
            else if (allowedExtension == MimeTypeUtils.VIDEO_EXTENSION)
            {
                throw new InvalidExtensionException.InvalidVideoExtensionException(allowedExtension, extension,
                        fileName);
            }
            else
            {
                throw new InvalidExtensionException(allowedExtension, extension, fileName);
            }
        }
    }

    /**
     * Determine whether the MIME type is the allowed MIME type
     *
     * @param extension
     * @param allowedExtension
     * @return
     */
    public static final boolean isAllowedExtension(String extension, String[] allowedExtension)
    {
        for (String str : allowedExtension)
        {
            if (str.equalsIgnoreCase(extension))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Get the suffix of the file name
     * 
     * @param file form file
     * @return suffix
     */
    public static final String getExtension(MultipartFile file)
    {
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        if (StringUtils.isEmpty(extension))
        {
            extension = MimeTypeUtils.getExtension(Objects.requireNonNull(file.getContentType()));
        }
        return extension;
    }
}
