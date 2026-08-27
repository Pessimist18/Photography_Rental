package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("order_item")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long equipmentId;

    /** 下单时器材名称快照（防止后期改名影响历史） */
    private String equipmentName;

    /** 下单时租金快照 */
    private BigDecimal dailyPrice;

    /** 下单时押金快照 */
    private BigDecimal deposit;

    private Integer quantity;

    /** 小计 = dailyPrice * 天数 * quantity */
    private BigDecimal subtotal;
}