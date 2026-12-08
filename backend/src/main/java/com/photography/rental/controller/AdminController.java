package com.photography.rental.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photography.rental.common.PageResult;
import com.photography.rental.common.Result;
import com.photography.rental.entity.*;
import com.photography.rental.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final EquipmentService equipmentService;
    private final OrderService orderService;
    private final UserService userService;

    /** 获取后台首页数据看板 */
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Map<String, Object> data = new HashMap<>();
        data.put("totalOrders", orderService.count());
        data.put("totalEquipment", equipmentService.count());
        data.put("totalUsers", userService.count());
        data.put("pendingOrders", orderService.count(
                new LambdaQueryWrapper<Order>().eq(Order::getStatus, "PENDING")));

        Page<Order> recentOrders = orderService.page(new Page<>(1, 10),
                new LambdaQueryWrapper<Order>().orderByDesc(Order::getCreatedAt));
        data.put("recentOrders", recentOrders.getRecords());
        return Result.success(data);
    }

    /** 器材分页列表（含状态） */
    @GetMapping("/equipment/list")
    public Result<PageResult<Equipment>> equipmentList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.from(
                equipmentService.getAdminPage(keyword, page, size)));
    }

    /** 修改器材状态（上架/下架/维修） */
    @PutMapping("/equipment/status/{id}")
    public Result<Void> updateEquipmentStatus(@PathVariable Long id,
                                              @RequestParam String status) {
        equipmentService.updateStatus(id, status);
        return Result.success();
    }

    /** 更新器材图片 */
    @PutMapping("/equipment/images/{id}")
    public Result<Void> updateEquipmentImages(@PathVariable Long id,
                                               @RequestBody Map<String, String> body) {
        Equipment eq = equipmentService.getById(id);
        if (eq == null) return Result.error(404, "器材不存在");
        eq.setImages(body.get("images"));
        equipmentService.updateById(eq);
        return Result.success();
    }

    /** 订单分页列表 */
    @GetMapping("/orders/list")
    public Result<PageResult<Order>> orderList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        return Result.success(PageResult.from(
                orderService.getAdminPage(status, page, size)));
    }

    /** 审批通过订单 */
    @PutMapping("/orders/approve/{id}")
    public Result<Void> approveOrder(@PathVariable Long id) {
        orderService.approveOrder(id);
        return Result.success();
    }

    /** 拒绝订单并释放档期 */
    @PutMapping("/orders/reject/{id}")
    public Result<Void> rejectOrder(@PathVariable Long id) {
        orderService.rejectOrder(id);
        return Result.success();
    }

    /** 用户分页列表 */
    @GetMapping("/users/list")
    public Result<PageResult<User>> userList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        Page<User> userPage = userService.getAdminPage(keyword, page, size);
        userPage.getRecords().forEach(user -> user.setPassword(null));
        return Result.success(PageResult.from(userPage));
    }

    /** 获取图表数据 */
    @GetMapping("/charts")
    public Result<Map<String, Object>> charts() {
        Map<String, Object> data = new HashMap<>();
        data.put("revenueTrend", orderService.getRevenueTrend(7));
        data.put("hotEquipment", orderService.getHotEquipment());
        data.put("orderStatus", orderService.getOrderStatusDistribution());
        return Result.success(data);
    }
}
