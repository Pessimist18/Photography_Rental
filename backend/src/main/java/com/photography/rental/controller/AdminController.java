package com.photography.rental.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photography.rental.common.Result;
import com.photography.rental.entity.*;
import com.photography.rental.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final EquipmentService equipmentService;
    private final OrderService orderService;
    private final UserService userService;
    private final ScheduleService scheduleService;

    /** 获取后台首页数据看板 */
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Map<String, Object> data = new HashMap<>();
        data.put("totalOrders", orderService.count());
        data.put("totalEquipment", equipmentService.count());
        data.put("totalUsers", userService.count());
        data.put("recentOrders", orderService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Order>()
                        .orderByDesc(Order::getCreatedAt)
                        .last("LIMIT 10")));
        return Result.success(data);
    }

    /** 器材列表（含状态） */
    @GetMapping("/equipment/list")
    public Result<List<Equipment>> equipmentList(
            @RequestParam(required = false) String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            return Result.success(equipmentService.list(
                    new LambdaQueryWrapper<Equipment>().like(Equipment::getName, keyword)));
        }
        return Result.success(equipmentService.list());
    }

    /** 修改器材状态（上架/下架/维修） */
    @PutMapping("/equipment/status/{id}")
    public Result<Void> updateEquipmentStatus(@PathVariable Long id,
                                              @RequestParam String status) {
        Equipment eq = equipmentService.getById(id);
        if (eq == null) return Result.error(404, "器材不存在");
        eq.setStatus(status);
        equipmentService.updateById(eq);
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

    /** 订单列表 */
    @GetMapping("/orders/list")
    public Result<List<Order>> orderList() {
        return Result.success(orderService.list());
    }

    /** 用户列表 */
    @GetMapping("/users/list")
    public Result<List<User>> userList() {
        return Result.success(userService.list());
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
