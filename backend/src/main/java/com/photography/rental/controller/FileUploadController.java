package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.common.BusinessException;
import com.photography.rental.service.FileUploadService;
import com.photography.rental.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
@Slf4j
public class FileUploadController {

    private final FileUploadService fileUploadService;
    private final FileStorageService fileStorageService;

    /**
     * 保存文件后，再在同一事务中维护 equipment_image 和 equipment.images。
     */
    @PostMapping
    public Result<String> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("equipmentId") Long equipmentId) {

        if (file.isEmpty()) {
            throw new BusinessException(400, "文件不能为空");
        }
        if (equipmentId == null) {
            throw new BusinessException(400, "必须指定器材ID");
        }

        FileStorageService.StoredFile storedFile = fileStorageService.store(file);
        try {
            fileUploadService.associateImage(equipmentId, storedFile.url());
        } catch (RuntimeException e) {
            fileStorageService.deleteQuietly(storedFile);
            throw e;
        }

        return Result.success(storedFile.url());
    }
}
