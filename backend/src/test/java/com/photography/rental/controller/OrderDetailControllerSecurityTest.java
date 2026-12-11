package com.photography.rental.controller;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.GlobalExceptionHandler;
import com.photography.rental.common.JwtAuthenticationFilter;
import com.photography.rental.common.JwtUtils;
import com.photography.rental.common.RestAccessDeniedHandler;
import com.photography.rental.common.RestAuthenticationEntryPoint;
import com.photography.rental.config.SecurityConfig;
import com.photography.rental.config.SpaFallbackFilter;
import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.entity.User;
import com.photography.rental.service.EquipmentService;
import com.photography.rental.service.CategoryService;
import com.photography.rental.service.OrderDetailService;
import com.photography.rental.service.OrderService;
import com.photography.rental.service.UserService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {OrderController.class, AdminController.class},
        excludeAutoConfiguration = UserDetailsServiceAutoConfiguration.class
)
@ContextConfiguration(classes = {
        OrderController.class,
        AdminController.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SpaFallbackFilter.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.cors.allowed-origin-patterns=http://localhost:5173",
        "spring.mvc.throw-exception-if-no-handler-found=true"
})
class OrderDetailControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtUtils jwtUtils;

    @MockBean
    private OrderService orderService;

    @MockBean
    private OrderDetailService orderDetailService;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private CategoryService categoryService;

    @MockBean
    private UserService userService;

    @BeforeEach
    void setUp() {
        when(orderService.count()).thenReturn(0L);
        when(orderService.count(any(Wrapper.class))).thenReturn(0L);
        when(equipmentService.count()).thenReturn(0L);
        when(orderService.page(any(), any(Wrapper.class))).thenReturn(new Page<>());
    }

    @Test
    void anonymousUserCannotViewOrderDetail() throws Exception {
        mockMvc.perform(get("/api/orders/11"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void normalUserCanViewOwnOrderDetailThroughUserEndpoint() throws Exception {
        mockToken("normal-token", "normal", "USER");
        User user = user(7L, "normal");
        when(userService.getOne(any(Wrapper.class))).thenReturn(user);
        when(orderDetailService.getUserOrderDetail(11L, 7L)).thenReturn(detail(11L, 7L));

        mockMvc.perform(get("/api/orders/11")
                        .header("Authorization", "Bearer normal-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(11))
                .andExpect(jsonPath("$.data.items[0].resourceNameSnapshot").value("Snapshot Camera"));
    }

    @Test
    void normalUserCannotUseAdminOrderDetailEndpoint() throws Exception {
        mockToken("normal-token", "normal", "USER");

        mockMvc.perform(get("/api/admin/orders/11")
                        .header("Authorization", "Bearer normal-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void adminCanViewAnyOrderThroughAdminEndpoint() throws Exception {
        mockToken("admin-token", "admin", "ADMIN");
        when(orderDetailService.getAdminOrderDetail(11L)).thenReturn(detail(11L, 7L));

        mockMvc.perform(get("/api/admin/orders/11")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.userId").value(7));
    }

    @Test
    void missingOrderReturnsNotFound() throws Exception {
        mockToken("normal-token", "normal", "USER");
        when(userService.getOne(any(Wrapper.class))).thenReturn(user(7L, "normal"));
        when(orderDetailService.getUserOrderDetail(404L, 7L))
                .thenThrow(new BusinessException(404, "订单不存在"));

        mockMvc.perform(get("/api/orders/404")
                        .header("Authorization", "Bearer normal-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("订单不存在"));
    }

    private void mockToken(String token, String username, String role) {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(username);
        when(claims.get("userId", Long.class)).thenReturn(1L);
        when(jwtUtils.parseToken(token)).thenReturn(claims);

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername(username)
                .password("unused")
                .roles(role)
                .build();
        when(userService.loadUserByUsername(username)).thenReturn(userDetails);
    }

    private User user(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setStatus(1);
        user.setRole("USER");
        return user;
    }

    private OrderDetailResponse detail(Long orderId, Long userId) {
        OrderDetailResponse response = new OrderDetailResponse();
        response.setId(orderId);
        response.setUserId(userId);
        response.setOrderNo("PHR-TEST-001");
        response.setStatus("PENDING");
        response.setTotalAmount(new BigDecimal("100.00"));
        response.setDepositAmount(BigDecimal.ZERO);
        response.setActualAmount(new BigDecimal("100.00"));

        com.photography.rental.dto.OrderItemDetailResponse item =
                new com.photography.rental.dto.OrderItemDetailResponse();
        item.setResourceType("EQUIPMENT");
        item.setResourceNameSnapshot("Snapshot Camera");
        item.setDailyPriceSnapshot(new BigDecimal("100.00"));
        item.setQuantity(1);
        item.setSubtotal(new BigDecimal("100.00"));
        response.setItems(List.of(item));
        return response;
    }
}
