package com.photography.rental.service;

import com.photography.rental.config.RuntimePathResolver;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.ImageUploadValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of(".jpg", ".jpeg", ".png", ".gif");

    private final Path uploadRoot;
    private final long maxFileSize;

    public FileStorageService(
            @Value("${app.upload.path}") String uploadPath,
            @Value("${app.upload.max-file-size}") DataSize maxFileSize) {
        this.uploadRoot = resolveFromWorkingDirectory(uploadPath);
        this.maxFileSize = maxFileSize.toBytes();
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "文件不能为空");
        }
        if (file.getSize() > maxFileSize) {
            throw new BusinessException(
                    400,
                    "图片大小不能超过 " + DataSize.ofBytes(maxFileSize).toMegabytes() + "MB");
        }

        String extension = safeExtension(file.getOriginalFilename());
        validateImageContent(file, extension);

        String savedName = UUID.randomUUID().toString().replace("-", "") + extension;
        Path destination = uploadRoot.resolve(savedName).normalize();
        if (!destination.startsWith(uploadRoot)) {
            throw new BusinessException(400, "文件路径不合法");
        }

        Path temporary = null;
        try {
            Files.createDirectories(uploadRoot);
            temporary = Files.createTempFile(uploadRoot, ".upload-", ".tmp");
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(
                    temporary,
                    destination,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (IOException e) {
            deletePathQuietly(temporary);
            log.error("Uploaded file save failed: root={}", uploadRoot, e);
            throw new BusinessException(500, "文件保存失败");
        }

        return new StoredFile(destination, "/uploads/" + savedName);
    }

    public void deleteQuietly(StoredFile storedFile) {
        if (storedFile != null) {
            deletePathQuietly(storedFile.path());
        }
    }

    void deletePathQuietly(Path path) {
        if (path == null) {
            return;
        }
        Path normalized = path.toAbsolutePath().normalize();
        if (!normalized.startsWith(uploadRoot)) {
            log.error("Refusing to delete uploaded file outside configured root: {}", normalized);
            return;
        }
        try {
            Files.deleteIfExists(normalized);
        } catch (IOException e) {
            log.error("Uploaded file compensation delete failed: path={}", normalized, e);
        }
    }

    private String safeExtension(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()
                || originalFilename.contains("..")
                || originalFilename.contains("/")
                || originalFilename.contains("\\")
                || originalFilename.indexOf('\0') >= 0) {
            throw new BusinessException(400, "文件名不合法");
        }

        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex <= 0) {
            throw new BusinessException(400, "只支持 jpg/png/gif 格式的图片");
        }
        String extension = originalFilename.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(400, "只支持 jpg/png/gif 格式的图片");
        }
        return extension;
    }

    private void validateImageContent(MultipartFile file, String extension) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(8);
            if (!ImageUploadValidator.matchesExtension(extension, header)) {
                throw new BusinessException(400, "文件内容与图片格式不匹配");
            }
        } catch (IOException e) {
            throw new BusinessException(400, "文件内容读取失败");
        }
    }

    private Path resolveFromWorkingDirectory(String configuredPath) {
        return RuntimePathResolver.resolve(configuredPath);
    }

    public record StoredFile(Path path, String url) {
    }
}
