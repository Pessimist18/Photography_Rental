package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("equipment_image")
public class EquipmentImage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long equipmentId;

    private String url;

    private Integer sort;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}