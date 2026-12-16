package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("`order`")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单号，如 PHR202408130001 */
    @TableField("order_no")
    private String orderNo;

    private Long userId;

    /** 总金额 */
    private BigDecimal totalAmount;

    /** 押金 */
    private BigDecimal depositAmount;

    /** 优惠金额 */
    private BigDecimal discountAmount;

    /** 下单时应付金额：totalAmount + depositAmount，不代表支付流水已确认 */
    private BigDecimal actualAmount;

    /** PENDING / PAID / RENTING / COMPLETED / CANCELLED / OVERDUE */
    private String status;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 列表展示：首个明细的资源类型（排序键：器材→摄影师→化妆师） */
    @TableField(exist = false)
    private String primaryResourceType;

    /** 列表展示：首个明细的资源名称（排序键） */
    @TableField(exist = false)
    private String primaryResourceName;

    /** 列表展示：订单包含的全部资源摘要，按明细顺序 */
    @TableField(exist = false)
    private List<ResourceSummary> resources;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResourceSummary {
        private String resourceType;
        private String resourceName;
    }
}
