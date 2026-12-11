package com.photography.rental.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Order detail response composed from the order snapshot and its item snapshots.
 */
@Data
public class OrderDetailResponse {

    private Long id;

    private String orderNo;

    private Long userId;

    /**
     * Populated only by the admin detail endpoint.
     */
    private OrderUserSummary user;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /**
     * PENDING / PAID / RENTING / COMPLETED / CANCELLED / OVERDUE
     */
    private String status;

    /**
     * Derived from status because the current schema has no separate payment field.
     */
    private String paymentStatus;

    private BigDecimal totalAmount;

    private BigDecimal depositAmount;

    private BigDecimal discountAmount;

    private BigDecimal actualAmount;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /**
     * Uses the same inclusive day rule as order creation pricing.
     */
    private Long rentalDays;

    private String remark;

    /**
     * Derived from status; no return-state column exists in the current schema.
     */
    private String returnStatus;

    private List<OrderItemDetailResponse> items;
}
