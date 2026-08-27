package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.OrderRequest;
import com.photography.rental.entity.*;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.OrderItemMapper;
import com.photography.rental.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService extends ServiceImpl<OrderMapper, Order> {

    private final OrderItemService orderItemService;
    private final EquipmentMapper equipmentMapper;
    private final ScheduleService scheduleService;

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    /**
     * 创建订单（事务：冲突校验→计算费用→建单→建档期→扣库存）
     */
    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(Long userId, OrderRequest request) {
        LocalDateTime startTime = request.getStartTime();
        LocalDateTime endTime = request.getEndTime();

        if (!startTime.isBefore(endTime)) {
            throw new BusinessException("开始时间必须早于结束时间");
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalDeposit = BigDecimal.ZERO;

        for (OrderRequest.OrderItemRequest item : request.getItems()) {
            Equipment eq = equipmentMapper.selectById(item.getEquipmentId());
            if (eq == null) throw new BusinessException("器材不存在");
            if (!"ON_SALE".equals(eq.getStatus())) throw new BusinessException(eq.getName() + " 已下架或维修中");
            if (eq.getAvailableStock() < item.getQuantity()) throw new BusinessException(eq.getName() + " 库存不足");

            // 核心：档期冲突校验
            List<Schedule> conflicts = scheduleService.checkConflict(eq.getId(), startTime, endTime);
            if (!conflicts.isEmpty()) throw new BusinessException(eq.getName() + " 该时段已被预订，请更换时间");

            long days = ChronoUnit.DAYS.between(startTime, endTime) + 1;
            BigDecimal amount = eq.getDailyPrice().multiply(BigDecimal.valueOf(days))
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            BigDecimal deposit = eq.getDeposit().multiply(BigDecimal.valueOf(item.getQuantity()));

            totalAmount = totalAmount.add(amount);
            totalDeposit = totalDeposit.add(deposit);

            OrderItem orderItem = new OrderItem();
            orderItem.setEquipmentId(eq.getId());
            orderItem.setEquipmentName(eq.getName());
            orderItem.setDailyPrice(eq.getDailyPrice());
            orderItem.setDeposit(eq.getDeposit());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setSubtotal(amount);
            orderItems.add(orderItem);
        }

        // 生成订单号
        String orderNo = "PHR" + System.currentTimeMillis() / 1000
                + String.format("%04d", Math.abs(UUID.randomUUID().hashCode()));

        // 保存订单
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setDepositAmount(totalDeposit);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setActualAmount(totalAmount.add(totalDeposit));
        order.setStatus("PENDING");
        order.setStartTime(startTime);
        order.setEndTime(endTime);
        order.setRemark(request.getRemark());
        this.save(order);

        // 保存订单明细
        for (OrderItem item : orderItems) {
            item.setOrderId(order.getId());
        }
        orderItemService.saveBatch(orderItems);


        // 创建档期
        for (OrderRequest.OrderItemRequest item : request.getItems()) {
            scheduleService.createSchedule(item.getEquipmentId(), order.getId(), startTime, endTime);
        }

        return order;
    }

    /** 取消订单（校验归属） */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId, Long currentUserId) {
        Order order = this.getById(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!order.getUserId().equals(currentUserId)) {
            throw new BusinessException(403, "无权操作该订单");
        }
        if (!"PENDING".equals(order.getStatus()) && !"PAID".equals(order.getStatus())) {
            throw new BusinessException("当前状态不允许取消");
        }
        order.setStatus("CANCELLED");
        this.updateById(order);

        List<Schedule> schedules = scheduleService.list(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getOrderId, orderId));
        for (Schedule s : schedules) scheduleService.cancelSchedule(s.getId());
    }

    /** 归还完成（校验归属） */
    @Transactional(rollbackFor = Exception.class)
    public void completeOrder(Long orderId, Long currentUserId) {
        Order order = this.getById(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!order.getUserId().equals(currentUserId)) {
            throw new BusinessException(403, "无权操作该订单");
        }
        if (!"RENTING".equals(order.getStatus())) throw new BusinessException("当前状态不允许归还");
        order.setStatus("COMPLETED");
        this.updateById(order);

        List<Schedule> schedules = scheduleService.list(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getOrderId, orderId));
        for (Schedule s : schedules) scheduleService.completeSchedule(s.getId());
    }

    /** Admin 审批通过 */
    @Transactional(rollbackFor = Exception.class)
    public void approveOrder(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!"PENDING".equals(order.getStatus())) throw new BusinessException("只有待审核订单可以审批");
        order.setStatus("PAID");
        this.updateById(order);
    }

    /** Admin 拒绝订单 */
    @Transactional(rollbackFor = Exception.class)
    public void rejectOrder(Long orderId) {
        Order order = this.getById(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!"PENDING".equals(order.getStatus())) throw new BusinessException("只有待审核订单可以拒绝");
        order.setStatus("CANCELLED");
        this.updateById(order);

        List<Schedule> schedules = scheduleService.list(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getOrderId, orderId));
        for (Schedule s : schedules) scheduleService.cancelSchedule(s.getId());
    }

    /** 获取用户订单列表 */
    public List<Order> getUserOrders(Long userId, int page, int size) {
        return this.list(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .orderByDesc(Order::getCreatedAt)
                .last("LIMIT " + ((page - 1) * size) + "," + size));
    }

    /** 近N天收入趋势 */
    public List<Map<String, Object>> getRevenueTrend(int days) {
        return orderMapper.selectRevenueTrend(days);
    }

    /** 热门器材Top5 */
    public List<Map<String, Object>> getHotEquipment() {
        return orderItemMapper.selectHotEquipment(5);
    }

    /** 订单状态分布 */
    public List<Map<String, Object>> getOrderStatusDistribution() {
        return orderMapper.selectStatusDistribution();
    }
}
