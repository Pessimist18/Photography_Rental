package com.photography.rental.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Historical order item snapshot returned by order detail queries.
 */
@Data
public class OrderItemDetailResponse {

    private Long id;

    private String resourceType;

    private Long resourceId;

    private String resourceNameSnapshot;

    /**
     * Legacy equipment snapshot fields retained for older equipment orders.
     */
    private Long equipmentId;

    private String equipmentNameSnapshot;

    private BigDecimal dailyPriceSnapshot;

    private Integer quantity;

    private BigDecimal depositSnapshot;

    private BigDecimal subtotal;
}
