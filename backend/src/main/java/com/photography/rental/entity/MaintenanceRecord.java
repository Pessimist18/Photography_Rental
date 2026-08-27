package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("maintenance_record")
public class MaintenanceRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long equipmentId;

    /** DAMAGE / REPAIR / INSPECTION */
    private String type;

    private String description;

    private BigDecimal cost;

    /** PENDING / IN_PROGRESS / COMPLETED */
    private String status;

    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}