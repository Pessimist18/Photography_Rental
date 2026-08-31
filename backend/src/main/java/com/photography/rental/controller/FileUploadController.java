package com.photography.rental.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photography.rental.common.Result;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.EquipmentImage;
import com.photography.rental.mapper.EquipmentImageMapper;
import com.photography.rental.mapper.EquipmentMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class FileUploadController {

    // 与 WebConfig 保持一致：使用 user.dir 作为基准目录
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + File.separator + "uploads" + File.separator;

    @Autowired
    private EquipmentImageMapper equipmentImageMapper;

    @Autowired
    private EquipmentMapper equipmentMapper;

    /**
     * 上传图片并关联到指定器材
     * 同时更新器材的 images JSON 字段和 equipment_image 表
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

        Equipment equipment = equipmentMapper.selectById(equipmentId);
        if (equipment == null) {
            return Result.error(404, "器材不存在");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        if (!ext.equalsIgnoreCase(".jpg") && !ext.equalsIgnoreCase(".jpeg")
                && !ext.equalsIgnoreCase(".png") && !ext.equalsIgnoreCase(".gif")) {
            return Result.error(400, "只支持 jpg/png/gif 格式的图片");
        }

        String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
        File dir = new File(UPLOAD_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File dest = new File(dir, savedName);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            return Result.error("文件保存失败：" + e.getMessage());
        }

        String url = "/uploads/" + savedName;

        // 存入 equipment_image 表
        EquipmentImage image = new EquipmentImage();
        image.setEquipmentId(equipmentId);
        image.setUrl(url);
        List<EquipmentImage> existing = equipmentImageMapper.selectList(
                new LambdaQueryWrapper<EquipmentImage>().eq(EquipmentImage::getEquipmentId, equipmentId)
                        .orderByDesc(EquipmentImage::getSort));
        image.setSort(existing.size());
        equipmentImageMapper.insert(image);

        // 更新 equipment.images JSON（追加到数组）
        List<String> imageUrls = new ArrayList<>();
        if (equipment.getImages() != null && !equipment.getImages().isEmpty()) {
            try {
                imageUrls = new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(equipment.getImages(), com.fasterxml.jackson.databind.type.TypeFactory
                                .defaultInstance().constructCollectionType(List.class, String.class));
            } catch (Exception ignored) {
            }
        }
        imageUrls.add(0, url);
        try {
            equipment.setImages(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(imageUrls));
            equipmentMapper.updateById(equipment);
        } catch (Exception e) {
            return Result.error("更新器材图片失败：" + e.getMessage());
        }

        return Result.success(url);
    }
}
