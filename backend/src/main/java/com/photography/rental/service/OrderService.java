package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.ResourceType;
import com.photography.rental.dto.OrderRequest;
import com.photography.rental.entity.*;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.MakeupArtistMapper;
import com.photography.rental.mapper.OrderItemMapper;
import com.photography.rental.mapper.OrderMapper;
import com.photography.rental.mapper.PhotographerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService extends ServiceImpl<OrderMapper, Order> {

    private final OrderItemService orderItemService;
    private final EquipmentMapper equipmentMapper;
    private final PhotographerMapper photographerMapper;
    private final MakeupArtistMapper makeupArtistMapper;
    private final ScheduleService scheduleService;

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    /**
     * 创建订单（事务：资源校验→计算费用→建单→建档期）
     */
    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(Long userId, OrderRequest request) {
        LocalDateTime startTime = request.getStartTime();
        LocalDateTime endTime = request.getEndTime();

        if (!startTime.isBefore(endTime)) {
            throw new BusinessException("开始时间必须早于结束时间");
        }

        // availableStock 是时段容量上限，不随单次预约直接递减。
        // 同一订单重复出现同一器材时，需要累计本次请求，避免单次校验各自通过但总量超卖。
        Map<Long, Integer> requestedEquipmentQuantities = new HashMap<>();
        Set<String> requestedPersonnel = new HashSet<>();

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalDeposit = BigDecimal.ZERO;

        for (OrderRequest.OrderItemRequest item : request.getItems()) {
            ResourceType resourceType = resolveResourceType(item);
            Long resourceId = resolveResourceId(item, resourceType);
            int quantity = resolveQuantity(item, resourceType);

            if (resourceType == ResourceType.EQUIPMENT) {
                // 行锁保证并发订单对同一器材串行校验时段占用。
                Equipment equipment = equipmentMapper.selectByIdForUpdate(resourceId);
                if (equipment == null) throw new BusinessException(404, "器材不存在");
                if (!"ON_SALE".equals(equipment.getStatus())) {
                    throw new BusinessException(equipment.getName() + " 已下架或维修中");
                }

                int capacity = resolveEquipmentCapacity(equipment);
                int requestedBefore = requestedEquipmentQuantities.getOrDefault(resourceId, 0);
                long occupied = scheduleService.getEquipmentOccupiedQuantity(resourceId, startTime, endTime);
                if (occupied + requestedBefore + quantity > capacity) {
                    long remaining = Math.max(0, capacity - occupied - requestedBefore);
                    throw new BusinessException(409,
                            equipment.getName() + " 该时段库存不足，剩余 " + remaining
                                    + "，本次需要 " + quantity);
                }
                requestedEquipmentQuantities.put(resourceId, requestedBefore + quantity);

                BigDecimal amount = calculateAmount(equipment.getDailyPrice(), startTime, endTime, quantity);
                BigDecimal deposit = calculateDeposit(equipment.getDeposit(), quantity);
                totalAmount = totalAmount.add(amount);
                totalDeposit = totalDeposit.add(deposit);

                OrderItem orderItem = new OrderItem();
                orderItem.setResourceType(resourceType.name());
                orderItem.setResourceId(equipment.getId());
                orderItem.setResourceName(equipment.getName());
                orderItem.setEquipmentId(equipment.getId());
                orderItem.setEquipmentName(equipment.getName());
                orderItem.setDailyPrice(equipment.getDailyPrice());
                orderItem.setDeposit(equipment.getDeposit());
                orderItem.setQuantity(quantity);
                orderItem.setSubtotal(amount);
                orderItems.add(orderItem);
                continue;
            }

            // 人员是独占资源，同一订单也不允许对同一人员重复提交。
            String personnelKey = resourceType.name() + ":" + resourceId;
            if (!requestedPersonnel.add(personnelKey)) {
                throw new BusinessException(409, "同一订单不能重复预约同一人员");
            }

            BookablePersonnel personnel = loadPersonnelForUpdate(resourceType, resourceId);
            if (personnel == null) {
                throw new BusinessException(404, resourceType == ResourceType.PHOTOGRAPHER ? "摄影师不存在" : "化妆师不存在");
            }
            if (!"AVAILABLE".equals(personnel.getStatus())) {
                throw new BusinessException(personnel.getName() + " 当前不可预约");
            }
            if (scheduleService.hasPersonnelConflict(resourceType, resourceId, startTime, endTime)) {
                throw new BusinessException(409, personnel.getName() + " 该时段已有预约，请更换时间");
            }

            BigDecimal amount = calculateAmount(personnel.getDailyPrice(), startTime, endTime, 1);
            BigDecimal deposit = calculateDeposit(personnel.getDeposit(), 1);
            totalAmount = totalAmount.add(amount);
            totalDeposit = totalDeposit.add(deposit);

            OrderItem orderItem = new OrderItem();
            orderItem.setResourceType(resourceType.name());
            orderItem.setResourceId(personnel.getId());
            orderItem.setResourceName(personnel.getName());
            orderItem.setDailyPrice(personnel.getDailyPrice());
            orderItem.setDeposit(deposit);
            orderItem.setQuantity(1);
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
        orderMapper.insert(order);

        // 保存订单明细
        for (OrderItem item : orderItems) {
            item.setOrderId(order.getId());
        }
        orderItemService.saveBatch(orderItems);

        // 每条订单明细对应一条档期，quantity 表示器材占用数量；人员 quantity 固定为 1。
        for (OrderItem item : orderItems) {
            scheduleService.createSchedule(
                    ResourceType.valueOf(item.getResourceType()),
                    item.getResourceId(),
                    item.getQuantity(),
                    order.getId(),
                    startTime,
                    endTime);
        }

        return order;
    }

    /** 定时刷新租赁状态：审批订单到开始时间自动转租赁中，超过结束时间转逾期 */
    @Scheduled(fixedDelayString = "${app.order.status-refresh-interval:60000}")
    @Transactional(rollbackFor = Exception.class)
    public void refreshRentalStatuses() {
        LocalDateTime now = LocalDateTime.now();

        List<Order> startedOrders = this.list(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, "PAID")
                .le(Order::getStartTime, now));
        for (Order order : startedOrders) {
            order.setStatus(order.getEndTime().isBefore(now) ? "OVERDUE" : "RENTING");
            this.updateById(order);
            activateSchedules(order.getId());
        }

        List<Order> expiredOrders = this.list(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, "RENTING")
                .lt(Order::getEndTime, now));
        for (Order order : expiredOrders) {
            order.setStatus("OVERDUE");
            this.updateById(order);
        }
    }

    private void activateSchedules(Long orderId) {
        List<Schedule> schedules = scheduleService.list(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getOrderId, orderId));
        for (Schedule schedule : schedules) {
            if ("BOOKED".equals(schedule.getStatus())) {
                schedule.setStatus("ACTIVE");
                scheduleService.updateById(schedule);
            }
        }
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
        if ("PAID".equals(order.getStatus()) && !order.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException("订单已进入租赁期，不能取消");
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
        if (!"RENTING".equals(order.getStatus()) && !"OVERDUE".equals(order.getStatus())) {
            throw new BusinessException("当前状态不允许归还");
        }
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

    /** 后台订单分页列表 */
    public Page<Order> getAdminPage(String status, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String orderStatus = status == null || status.isBlank() ? null : status.trim();
        return this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<Order>()
                .eq(orderStatus != null, Order::getStatus, orderStatus)
                .orderByDesc(Order::getCreatedAt));
    }

    /** 获取用户订单分页列表 */
    public Page<Order> getUserOrders(Long userId, String status, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String orderStatus = status == null || status.isBlank() ? null : status.trim();
        return this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .eq(orderStatus != null, Order::getStatus, orderStatus)
                .orderByDesc(Order::getCreatedAt));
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

    private ResourceType resolveResourceType(OrderRequest.OrderItemRequest item) {
        if (item.getResourceType() != null) {
            return item.getResourceType();
        }
        if (item.getEquipmentId() != null) {
            return ResourceType.EQUIPMENT;
        }
        throw new BusinessException(400, "资源类型不能为空");
    }

    private Long resolveResourceId(OrderRequest.OrderItemRequest item, ResourceType resourceType) {
        if (item.getResourceId() != null) {
            return item.getResourceId();
        }
        if (resourceType == ResourceType.EQUIPMENT && item.getEquipmentId() != null) {
            return item.getEquipmentId();
        }
        throw new BusinessException(400, "资源ID不能为空");
    }

    private int resolveQuantity(OrderRequest.OrderItemRequest item, ResourceType resourceType) {
        int quantity = item.getQuantity() == null ? 1 : item.getQuantity();
        if (quantity < 1) {
            throw new BusinessException(400, "预约数量至少为1");
        }
        if (resourceType != ResourceType.EQUIPMENT && quantity != 1) {
            throw new BusinessException(400, "摄影师/化妆师数量固定为1");
        }
        return quantity;
    }

    private int resolveEquipmentCapacity(Equipment equipment) {
        Integer availableStock = equipment.getAvailableStock();
        if (availableStock == null) {
            availableStock = equipment.getStock();
        }
        if (availableStock == null || availableStock < 0) {
            throw new BusinessException(400, equipment.getName() + " 库存配置不合法");
        }
        return availableStock;
    }

    private BookablePersonnel loadPersonnelForUpdate(ResourceType resourceType, Long resourceId) {
        return switch (resourceType) {
            case PHOTOGRAPHER -> photographerMapper.selectByIdForUpdate(resourceId);
            case MAKEUP_ARTIST -> makeupArtistMapper.selectByIdForUpdate(resourceId);
            default -> throw new BusinessException(400, "人员资源类型不合法");
        };
    }

    private BigDecimal calculateAmount(
            BigDecimal unitPrice, LocalDateTime startTime, LocalDateTime endTime, int quantity) {
        if (unitPrice == null) {
            return BigDecimal.ZERO;
        }
        long days = ChronoUnit.DAYS.between(startTime, endTime) + 1;
        return unitPrice.multiply(BigDecimal.valueOf(days)).multiply(BigDecimal.valueOf(quantity));
    }

    private BigDecimal calculateDeposit(BigDecimal unitDeposit, int quantity) {
        if (unitDeposit == null) {
            return BigDecimal.ZERO;
        }
        return unitDeposit.multiply(BigDecimal.valueOf(quantity));
    }
}
