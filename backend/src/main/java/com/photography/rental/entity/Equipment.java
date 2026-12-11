package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("equipment")
public class Equipment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long categoryId;

    private String name;

    private String brand;

    private String model;

    private String description;

    /** 日租金 */
    private BigDecimal dailyPrice;

    /** 押金 */
    private BigDecimal deposit;

    /** 总库存 */
    private Integer stock;

    /** 可用库存 */
    private Integer availableStock;

    /** 响应展示字段：租期容量上限，不落库 */
    @TableField(exist = false)
    private Integer capacityStock;

    /** 响应展示字段：可用量统计租期起点 */
    @TableField(exist = false)
    private LocalDateTime stockPeriodStart;

    /** 响应展示字段：可用量统计租期终点 */
    @TableField(exist = false)
    private LocalDateTime stockPeriodEnd;

    /** 图片列表JSON，前端解析 */
    private String images;

    /** ON_SALE / OFF_SALE / MAINTENANCE */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
