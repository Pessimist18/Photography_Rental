package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.dto.OrderItemDetailResponse;
import com.photography.rental.dto.OrderUserSummary;
import com.photography.rental.entity.Order;
import com.photography.rental.entity.OrderItem;
import com.photography.rental.entity.User;
import com.photography.rental.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Read-only order detail queries. Items are read from order_item snapshots and
 * are never enriched from current equipment or personnel records.
 */
@Service
@RequiredArgsConstructor
public class OrderDetailService {

    private final OrderMapper orderMapper;
    private final OrderItemService orderItemService;
    private final UserService userService;

    @Transactional(readOnly = true)
    public OrderDetailResponse getUserOrderDetail(Long orderId, Long currentUserId) {
        Order order = requireOrder(orderId);
        if (currentUserId == null || !currentUserId.equals(order.getUserId())) {
            throw new BusinessException(403, "无权查看该订单");
        }
        return buildDetail(order, false);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getAdminOrderDetail(Long orderId) {
        Order order = requireOrder(orderId);
        return buildDetail(order, true);
    }

    private Order requireOrder(Long orderId) {
        Order order = orderId == null ? null : orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        return order;
    }

    private OrderDetailResponse buildDetail(Order order, boolean includeUser) {
        // One query for all items; resource tables are intentionally not queried.
        List<OrderItem> orderItems = orderItemService.list(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, order.getId())
                        .orderByAsc(OrderItem::getId)
        );

        OrderDetailResponse response = new OrderDetailResponse();
        response.setId(order.getId());
        response.setOrderNo(order.getOrderNo());
        response.setUserId(order.getUserId());
        response.setCreatedAt(order.getCreatedAt());
        response.setUpdatedAt(order.getUpdatedAt());
        response.setStatus(order.getStatus());
        response.setPaymentStatus(resolvePaymentStatus(order.getStatus()));
        response.setTotalAmount(order.getTotalAmount());
        response.setDepositAmount(order.getDepositAmount());
        response.setDiscountAmount(order.getDiscountAmount());
        response.setActualAmount(order.getActualAmount());
        response.setStartTime(order.getStartTime());
        response.setEndTime(order.getEndTime());
        response.setRentalDays(resolveRentalDays(order.getStartTime(), order.getEndTime()));
        response.setRemark(order.getRemark());
        response.setReturnStatus(resolveReturnStatus(order.getStatus()));
        response.setItems(orderItems.stream().map(this::toItemResponse).toList());

        if (includeUser) {
            response.setUser(toUserSummary(userService.getById(order.getUserId())));
        }
        return response;
    }

    private OrderItemDetailResponse toItemResponse(OrderItem item) {
        OrderItemDetailResponse response = new OrderItemDetailResponse();
        response.setId(item.getId());
        response.setResourceType(item.getResourceType());
        response.setResourceId(item.getResourceId());
        response.setResourceNameSnapshot(firstNonBlank(item.getResourceName(), item.getEquipmentName()));
        response.setEquipmentId(item.getEquipmentId());
        response.setEquipmentNameSnapshot(item.getEquipmentName());
        response.setDailyPriceSnapshot(item.getDailyPrice());
        response.setQuantity(item.getQuantity());
        response.setDepositSnapshot(item.getDeposit());
        response.setSubtotal(item.getSubtotal());
        return response;
    }

    private OrderUserSummary toUserSummary(User user) {
        if (user == null) {
            return null;
        }
        OrderUserSummary summary = new OrderUserSummary();
        summary.setId(user.getId());
        summary.setUsername(user.getUsername());
        summary.setRealName(user.getRealName());
        summary.setPhone(user.getPhone());
        summary.setEmail(user.getEmail());
        summary.setRole(user.getRole());
        summary.setStatus(user.getStatus());
        return summary;
    }

    private Long resolveRentalDays(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            return null;
        }
        return ChronoUnit.DAYS.between(startTime, endTime) + 1;
    }

    private String resolvePaymentStatus(String status) {
        if (status == null) {
            return "UNKNOWN";
        }
        return switch (status) {
            case "PAID", "RENTING", "COMPLETED", "OVERDUE" -> "PAID";
            case "PENDING" -> "UNPAID";
            // Cancellation does not retain whether the order had previously been paid.
            default -> "UNKNOWN";
        };
    }

    private String resolveReturnStatus(String status) {
        if ("COMPLETED".equals(status)) {
            return "RETURNED";
        }
        if ("RENTING".equals(status) || "OVERDUE".equals(status)) {
            return "NOT_RETURNED";
        }
        return "NOT_APPLICABLE";
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }
}
