package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.common.ImageUploadValidator;
import com.photography.rental.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileUploadService fileUploadService;

    @Value("${app.upload.path}")
    private String uploadPath;

    @Value("${app.upload.max-file-size}")
    private DataSize maxFileSize;

    /**
     * 保存文件后，再在同一事务中维护 equipment_image 和 equipment.images。
     */
    @PostMapping
    public Result<String> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("equipmentId") Long equipmentId) {

        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }
        if (equipmentId == null) {
            return Result.error(400, "必须指定器材ID");
        }
        if (file.getSize() > maxFileSize.toBytes()) {
            return Result.error(400, "图片大小不能超过 " + maxFileSize.toMegabytes() + "MB");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase(Locale.ROOT);
        }
        if (!ext.equals(".jpg") && !ext.equals(".jpeg")
                && !ext.equals(".png") && !ext.equals(".gif")) {
            return Result.error(400, "只支持 jpg/png/gif 格式的图片");
        }
        if (!hasValidImageHeader(file, ext)) {
            return Result.error(400, "文件内容与图片格式不匹配");
        }

        String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
        File dir = resolveUploadDir();
        if (!dir.exists() && !dir.mkdirs()) {
            return Result.error("上传目录创建失败");
        }
        File dest = new File(dir, savedName);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            return Result.error("文件保存失败：" + e.getMessage());
        }

        String url = "/uploads/" + savedName;
        fileUploadService.associateImage(equipmentId, url);
        return Result.success(url);
    }

    private boolean hasValidImageHeader(MultipartFile file, String ext) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(8);
            return ImageUploadValidator.matchesExtension(ext, header);
        } catch (IOException e) {
            return false;
        }
    }

    private File resolveUploadDir() {
        Path configuredPath = Paths.get(uploadPath);
        Path resolvedPath = configuredPath.isAbsolute()
                ? configuredPath
                : Paths.get(System.getProperty("user.dir")).resolve(uploadPath).normalize();
        return resolvedPath.toFile();
    }
}
