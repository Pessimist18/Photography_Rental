package com.photography.rental.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.PageResult;
import com.photography.rental.common.Result;
import com.photography.rental.dto.CategoryRequest;
import com.photography.rental.dto.EquipmentCreateRequest;
import com.photography.rental.dto.EquipmentUpdateRequest;
import com.photography.rental.dto.OrderDetailResponse;
import com.photography.rental.dto.StockAdjustmentRequest;
import com.photography.rental.entity.*;
import com.photography.rental.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final EquipmentService equipmentService;
    private final OrderService orderService;
    private final OrderDetailService orderDetailService;
    private final UserService userService;
    private final CategoryService categoryService;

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
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        return Result.success(PageResult.from(
                equipmentService.getAdminPage(keyword, page, size, startTime, endTime)));
    }

    /** 修改器材状态（上架/下架/维修） */
    @PutMapping("/equipment/status/{id}")
    public Result<Void> updateEquipmentStatus(@PathVariable Long id,
                                              @RequestParam String status) {
        equipmentService.updateStatus(id, status);
        return Result.success();
    }

    /** 新增器材 */
    @PostMapping("/equipment")
    public Result<Equipment> createEquipment(
            @Valid @RequestBody EquipmentCreateRequest request) {
        return Result.success(equipmentService.createEquipment(request));
    }

    /** 编辑器材基础信息，库存单独调整 */
    @PutMapping("/equipment/{id}")
    public Result<Equipment> updateEquipment(
            @PathVariable Long id,
            @Valid @RequestBody EquipmentUpdateRequest request) {
        return Result.success(equipmentService.updateEquipment(id, request));
    }

    /** 调整器材总库存与时段容量，并校验有效预约占用峰值 */
    @PutMapping("/equipment/{id}/stock")
    public Result<Equipment> adjustEquipmentStock(
            @PathVariable Long id,
            @Valid @RequestBody StockAdjustmentRequest request) {
        return Result.success(equipmentService.adjustStock(id, request.getStock()));
    }

    /** 分类列表 */
    @GetMapping("/categories/list")
    public Result<List<Category>> categoryList() {
        return Result.success(categoryService.list(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSort)
                        .orderByAsc(Category::getId)));
    }

    /** 新增分类 */
    @PostMapping("/categories")
    public Result<Category> createCategory(@Valid @RequestBody CategoryRequest request) {
        return Result.success(categoryService.createCategory(request));
    }

    /** 编辑分类 */
    @PutMapping("/categories/{id}")
    public Result<Category> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        return Result.success(categoryService.updateCategory(id, request));
    }

    /** 删除分类；仍被器材引用时拒绝 */
    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return Result.success();
    }

    /** 更新器材图片 */
    @PutMapping("/equipment/images/{id}")
    public Result<Void> updateEquipmentImages(@PathVariable Long id,
                                               @RequestBody Map<String, String> body) {
        Equipment eq = equipmentService.getById(id);
        if (eq == null) throw new BusinessException(404, "器材不存在");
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

    /** 管理员查看任意订单详情 */
    @GetMapping("/orders/{id}")
    public Result<OrderDetailResponse> orderDetail(@PathVariable Long id) {
        return Result.success(orderDetailService.getAdminOrderDetail(id));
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

    /** 管理员强制归还：完成租赁中/已逾期订单并同步释放档期 */
    @PutMapping("/orders/complete/{id}")
    public Result<Void> completeOrder(@PathVariable Long id) {
        orderService.adminCompleteOrder(id);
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
        data.put("revenueTrendScope", "近7天创建且已完成订单的租金及服务费应计额（扣优惠，不含押金）");
        data.put("hotEquipment", orderService.getHotEquipment());
        data.put("orderStatus", orderService.getOrderStatusDistribution());
        return Result.success(data);
    }
}
