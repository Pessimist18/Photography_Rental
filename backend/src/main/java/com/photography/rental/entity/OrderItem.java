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

    /** EQUIPMENT / PHOTOGRAPHER / MAKEUP_ARTIST */
    private String resourceType;

    /** 资源表主键，按 resourceType 区分命名空间 */
    private Long resourceId;

    /** 下单时资源名称快照 */
    private String resourceName;

    /** 兼容旧器材订单字段，人员订单为空 */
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
