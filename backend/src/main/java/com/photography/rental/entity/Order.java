package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
}
