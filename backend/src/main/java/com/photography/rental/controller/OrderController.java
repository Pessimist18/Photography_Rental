package com.photography.rental.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photography.rental.common.PageResult;
import com.photography.rental.common.Result;
import com.photography.rental.common.SecurityContextHelper;
import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.dto.OrderRequest;
import com.photography.rental.entity.Order;
import com.photography.rental.entity.User;
import com.photography.rental.service.OrderDetailService;
import com.photography.rental.service.OrderService;
import com.photography.rental.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderDetailService orderDetailService;
    private final UserService userService;

    private Long getCurrentUserId() {
        String username = SecurityContextHelper.getCurrentUsername();
        if (username == null) throw new RuntimeException("未登录");
        User user = userService.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) throw new RuntimeException("用户不存在");
        return user.getId();
    }

    @PostMapping("/create")
    public Result<Order> create(@Valid @RequestBody OrderRequest request) {
        return Result.success(orderService.createOrder(getCurrentUserId(), request));
    }

    @PutMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        Long currentUserId = getCurrentUserId();
        orderService.cancelOrder(id, currentUserId);
        return Result.success();
    }

    @PutMapping("/complete/{id}")
    public Result<Void> complete(@PathVariable Long id) {
        Long currentUserId = getCurrentUserId();
        orderService.completeOrder(id, currentUserId);
        return Result.success();
    }

    @GetMapping("/my")
    public Result<PageResult<Order>> myOrders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(PageResult.from(
                orderService.getUserOrders(getCurrentUserId(), status, page, size)));
    }

    @GetMapping("/{id}")
    public Result<OrderDetailResponse> detail(@PathVariable Long id) {
        return Result.success(orderDetailService.getUserOrderDetail(id, getCurrentUserId()));
    }
}
