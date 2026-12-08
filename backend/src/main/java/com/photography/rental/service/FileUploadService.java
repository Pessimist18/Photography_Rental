package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.TypeFactory;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.EquipmentImage;
import com.photography.rental.mapper.EquipmentImageMapper;
import com.photography.rental.mapper.EquipmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FileUploadService {

    private final EquipmentImageMapper equipmentImageMapper;
    private final EquipmentMapper equipmentMapper;
    private final ObjectMapper objectMapper;

    /**
     * 保存图片与器材的数据库关联；调用前文件应已写入磁盘。
     */
    @Transactional(rollbackFor = Exception.class)
    public void associateImage(Long equipmentId, String url) {
        Equipment equipment = equipmentMapper.selectById(equipmentId);
        if (equipment == null) throw new BusinessException(404, "器材不存在");

        EquipmentImage image = new EquipmentImage();
        image.setEquipmentId(equipmentId);
        image.setUrl(url);
        List<EquipmentImage> existing = equipmentImageMapper.selectList(
                new LambdaQueryWrapper<EquipmentImage>().eq(EquipmentImage::getEquipmentId, equipmentId)
                        .orderByDesc(EquipmentImage::getSort));
        image.setSort(existing.size());
        equipmentImageMapper.insert(image);

        List<String> imageUrls = new ArrayList<>();
        if (equipment.getImages() != null && !equipment.getImages().isEmpty()) {
            try {
                imageUrls = objectMapper.readValue(equipment.getImages(), TypeFactory
                        .defaultInstance().constructCollectionType(List.class, String.class));
            } catch (JsonProcessingException e) {
                throw new BusinessException("器材图片数据格式错误，无法追加图片");
            }
        }
        imageUrls.add(0, url);
        try {
            equipment.setImages(objectMapper.writeValueAsString(imageUrls));
            equipmentMapper.updateById(equipment);
        } catch (JsonProcessingException e) {
            throw new BusinessException("更新器材图片失败：" + e.getMessage());
        }
    }
}
