package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("schedule")
public class Schedule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long equipmentId;

    /** EQUIPMENT / PHOTOGRAPHER / MAKEUP_ARTIST */
    private String resourceType;

    /** 资源表主键，按 resourceType 区分命名空间 */
    private Long resourceId;

    /** 本次档期占用的数量；人员类固定为 1 */
    private Integer quantity;

    private Long orderId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** BOOKED / ACTIVE / COMPLETED / CANCELLED */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
