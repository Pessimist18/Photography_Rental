package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.entity.Order;
import com.photography.rental.entity.OrderItem;
import com.photography.rental.entity.User;
import com.photography.rental.mapper.OrderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderDetailServiceTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemService orderItemService;

    @Mock
    private UserService userService;

    private OrderDetailService orderDetailService;

    @BeforeEach
    void setUp() {
        orderDetailService = new OrderDetailService(orderMapper, orderItemService, userService);
    }

    @Test
    void userCanViewOwnOrderWithoutLoadingAdminUserSummary() {
        Order order = order(11L, 7L, "PENDING");
        when(orderMapper.selectById(11L)).thenReturn(order);
        when(orderItemService.list(any(Wrapper.class))).thenReturn(List.of(item(101L, 11L, "EQUIPMENT")));

        OrderDetailResponse response = orderDetailService.getUserOrderDetail(11L, 7L);

        assertThat(response.getId()).isEqualTo(11L);
        assertThat(response.getUserId()).isEqualTo(7L);
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getUser()).isNull();
        verify(userService, never()).getById(any());
    }

    @Test
    void userCannotViewAnotherUsersOrder() {
        when(orderMapper.selectById(11L)).thenReturn(order(11L, 7L, "PAID"));

        assertThatThrownBy(() -> orderDetailService.getUserOrderDetail(11L, 8L))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> {
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getCode()).isEqualTo(403);
                    assertThat(businessException.getMessage()).isEqualTo("无权查看该订单");
                });

        verify(orderItemService, never()).list(any(Wrapper.class));
    }

    @Test
    void nonexistentOrderReturnsNotFound() {
        when(orderMapper.selectById(404L)).thenReturn(null);

        assertThatThrownBy(() -> orderDetailService.getUserOrderDetail(404L, 7L))
                .isInstanceOf(BusinessException.class)
                .satisfies(error -> {
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getCode()).isEqualTo(404);
                    assertThat(businessException.getMessage()).isEqualTo("订单不存在");
                });
    }

    @Test
    void adminCanViewAnyOrderAndReceivesSafeUserSummary() {
        Order order = order(11L, 7L, "RENTING");
        User user = new User();
        user.setId(7L);
        user.setUsername("owner");
        user.setRealName("Order Owner");
        user.setPhone("13800138000");
        user.setEmail("owner@example.com");
        user.setRole("USER");
        user.setStatus(1);
        user.setPassword("must-not-be-exposed");

        when(orderMapper.selectById(11L)).thenReturn(order);
        when(orderItemService.list(any(Wrapper.class))).thenReturn(List.of(item(101L, 11L, "EQUIPMENT")));
        when(userService.getById(7L)).thenReturn(user);

        OrderDetailResponse response = orderDetailService.getAdminOrderDetail(11L);

        assertThat(response.getUser()).isNotNull();
        assertThat(response.getUser().getId()).isEqualTo(7L);
        assertThat(response.getUser().getUsername()).isEqualTo("owner");
        assertThat(response.getPaymentStatus()).isEqualTo("PAID");
        assertThat(response.getReturnStatus()).isEqualTo("NOT_RETURNED");
    }

    @Test
    void multipleItemsUseOneBatchQueryAndReturnHistoricalSnapshots() {
        Order order = order(11L, 7L, "COMPLETED");
        OrderItem equipment = item(101L, 11L, "EQUIPMENT");
        equipment.setResourceId(1L);
        equipment.setResourceName("Snapshot Camera");
        equipment.setEquipmentId(1L);
        equipment.setEquipmentName("Snapshot Camera");
        equipment.setDailyPrice(new BigDecimal("88.50"));
        equipment.setDeposit(new BigDecimal("200.00"));
        equipment.setQuantity(2);
        equipment.setSubtotal(new BigDecimal("177.00"));

        OrderItem photographer = item(102L, 11L, "PHOTOGRAPHER");
        photographer.setResourceId(9L);
        photographer.setResourceName("Snapshot Photographer");
        photographer.setDailyPrice(new BigDecimal("300.00"));
        photographer.setDeposit(new BigDecimal("50.00"));
        photographer.setQuantity(1);
        photographer.setSubtotal(new BigDecimal("300.00"));

        OrderItem makeupArtist = item(103L, 11L, "MAKEUP_ARTIST");
        makeupArtist.setResourceId(20L);
        makeupArtist.setResourceName("Snapshot Makeup Artist");
        makeupArtist.setDailyPrice(new BigDecimal("260.00"));
        makeupArtist.setDeposit(BigDecimal.ZERO);
        makeupArtist.setQuantity(1);
        makeupArtist.setSubtotal(new BigDecimal("260.00"));

        when(orderMapper.selectById(11L)).thenReturn(order);
        when(orderItemService.list(any(Wrapper.class))).thenReturn(List.of(equipment, photographer, makeupArtist));

        OrderDetailResponse response = orderDetailService.getUserOrderDetail(11L, 7L);

        assertThat(response.getItems()).hasSize(3);
        assertThat(response.getItems().get(0).getResourceNameSnapshot()).isEqualTo("Snapshot Camera");
        assertThat(response.getItems().get(0).getDailyPriceSnapshot()).isEqualByComparingTo("88.50");
        assertThat(response.getItems().get(1).getResourceNameSnapshot()).isEqualTo("Snapshot Photographer");
        assertThat(response.getItems().get(2).getResourceType()).isEqualTo("MAKEUP_ARTIST");
        assertThat(response.getRentalDays()).isEqualTo(3L);
        assertThat(response.getReturnStatus()).isEqualTo("RETURNED");
        verify(orderItemService, times(1)).list(any(Wrapper.class));
    }

    private Order order(Long id, Long userId, String status) {
        Order order = new Order();
        order.setId(id);
        order.setOrderNo("PHR-TEST-001");
        order.setUserId(userId);
        order.setTotalAmount(new BigDecimal("700.00"));
        order.setDepositAmount(new BigDecimal("300.00"));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setActualAmount(new BigDecimal("1000.00"));
        order.setStatus(status);
        order.setStartTime(LocalDateTime.of(2026, 12, 10, 9, 0));
        order.setEndTime(LocalDateTime.of(2026, 12, 12, 18, 0));
        order.setRemark("studio booking");
        return order;
    }

    private OrderItem item(Long id, Long orderId, String resourceType) {
        OrderItem item = new OrderItem();
        item.setId(id);
        item.setOrderId(orderId);
        item.setResourceType(resourceType);
        item.setResourceId(1L);
        item.setResourceName("Snapshot Resource");
        item.setDailyPrice(new BigDecimal("100.00"));
        item.setDeposit(BigDecimal.ZERO);
        item.setQuantity(1);
        item.setSubtotal(new BigDecimal("100.00"));
        return item;
    }
}
