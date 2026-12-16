package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.OrderStatusRules;
import com.photography.rental.common.ResourceType;
import com.photography.rental.dto.OrderRequest;
import com.photography.rental.entity.*;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.MakeupArtistMapper;
import com.photography.rental.mapper.OrderItemMapper;
import com.photography.rental.mapper.OrderMapper;
import com.photography.rental.mapper.PhotographerMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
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
    private final Clock businessClock;

    /**
     * 创建订单（事务：资源校验→计算费用→建单→建档期）
     */
    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(Long userId, OrderRequest request) {
        List<NormalizedItem> normalizedItems = normalizeItems(request);
        Order idempotentOrder = findIdempotentOrder(userId, request, normalizedItems);
        if (idempotentOrder != null) {
            return idempotentOrder;
        }

        LocalDateTime startTime = request.getStartTime();
        LocalDateTime endTime = request.getEndTime();

        if (!startTime.isBefore(endTime)) {
            throw new BusinessException(400, "开始时间必须早于结束时间");
        }
        if (!startTime.isAfter(LocalDateTime.now(businessClock))) {
            throw new BusinessException(400, "预约开始时间必须晚于当前时间");
        }

        LockedResources lockedResources = lockResources(normalizedItems);
        idempotentOrder = findIdempotentOrder(userId, request, normalizedItems);
        if (idempotentOrder != null) {
            return idempotentOrder;
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalDeposit = BigDecimal.ZERO;

        Map<Long, Long> occupiedBeforeByEquipment = validateEquipmentCapacities(
                normalizedItems, lockedResources.equipmentById(), startTime, endTime);
        validatePersonnelAvailability(normalizedItems, lockedResources.personnelByKey(), startTime, endTime);

        for (NormalizedItem item : normalizedItems) {
            ResourceType resourceType = item.resourceType();
            Long resourceId = item.resourceId();
            int quantity = item.quantity();

            BigDecimal amount;
            BigDecimal deposit;
            OrderItem orderItem = new OrderItem();
            orderItem.setResourceType(resourceType.name());
            orderItem.setResourceId(resourceId);
            orderItem.setQuantity(quantity);

            if (resourceType == ResourceType.EQUIPMENT) {
                Equipment equipment = lockedResources.equipmentById().get(resourceId);
                amount = calculateAmount(equipment.getDailyPrice(), startTime, endTime, quantity);
                deposit = calculateDeposit(equipment.getDeposit(), quantity);
                orderItem.setResourceName(equipment.getName());
                orderItem.setEquipmentId(equipment.getId());
                orderItem.setEquipmentName(equipment.getName());
                orderItem.setDailyPrice(equipment.getDailyPrice());
                orderItem.setDeposit(equipment.getDeposit());
            } else {
                BookablePersonnel personnel = lockedResources.personnelByKey().get(
                        new ResourceKey(resourceType, resourceId));
                amount = calculateAmount(personnel.getDailyPrice(), startTime, endTime, 1);
                deposit = calculateDeposit(personnel.getDeposit(), 1);
                orderItem.setResourceName(personnel.getName());
                orderItem.setDailyPrice(personnel.getDailyPrice());
                orderItem.setDeposit(deposit);
            }
            totalAmount = totalAmount.add(amount);
            totalDeposit = totalDeposit.add(deposit);
            orderItem.setSubtotal(amount);
            orderItems.add(orderItem);
        }

        String orderNo = idempotentOrderNo(request);

        // 保存订单
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setDepositAmount(totalDeposit);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setActualAmount(totalAmount.add(totalDeposit));
        order.setStatus(OrderStatusRules.PENDING);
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

        logReservation(normalizedItems, lockedResources.equipmentById(), orderNo,
                startTime, endTime, occupiedBeforeByEquipment);

        return order;
    }

    private Order findIdempotentOrder(
            Long userId,
            OrderRequest request,
            List<NormalizedItem> normalizedItems) {
        if (request.getRequestId() == null) {
            return null;
        }

        Order existing = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, request.getRequestId())
                .last("LIMIT 1"));
        if (existing == null) {
            return null;
        }
        verifyIdempotentOrder(userId, request, normalizedItems, existing);
        return existing;
    }

    private void verifyIdempotentOrder(
            Long userId,
            OrderRequest request,
            List<NormalizedItem> normalizedItems,
            Order existing) {
        if (!Objects.equals(existing.getUserId(), userId)) {
            throw new BusinessException(409, "幂等键已被其他订单使用");
        }

        List<String> expectedItems = normalizedItems.stream()
                .map(item -> item.resourceType() + ":" + item.resourceId() + ":" + item.quantity())
                .sorted()
                .toList();
        List<String> existingItems = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, existing.getId())
                        .orderByAsc(OrderItem::getId))
                .stream()
                .map(item -> item.getResourceType() + ":" + item.getResourceId() + ":" + item.getQuantity())
                .sorted()
                .toList();

        boolean sameOrder = Objects.equals(existing.getStartTime(), request.getStartTime())
                && Objects.equals(existing.getEndTime(), request.getEndTime())
                && Objects.equals(existing.getRemark(), request.getRemark())
                && expectedItems.equals(existingItems);
        if (!sameOrder) {
            throw new BusinessException(409, "幂等键已被其他订单使用");
        }
    }

    private String idempotentOrderNo(OrderRequest request) {
        if (request.getRequestId() != null) {
            return request.getRequestId();
        }
        return "PHR" + System.currentTimeMillis() / 1000
                + String.format("%04d", Math.abs(UUID.randomUUID().hashCode()));
    }

    private void logReservation(
            List<NormalizedItem> items,
            Map<Long, Equipment> equipmentById,
            String orderNo,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Map<Long, Long> occupiedBeforeByEquipment) {
        items.stream()
                .filter(item -> item.resourceType() == ResourceType.EQUIPMENT)
                .forEach(item -> {
                    Equipment equipment = equipmentById.get(item.resourceId());
                    long occupiedAfter = scheduleService.getEquipmentOccupiedQuantity(
                            equipment.getId(), startTime, endTime);
                    log.info("Equipment stock reserved: orderNo={}, equipmentId={}, quantity={}, "
                                    + "capacity={}, occupiedBefore={}, occupiedAfter={}, period={}->{}",
                            orderNo, equipment.getId(), item.quantity(), equipment.getAvailableStock(),
                            occupiedBeforeByEquipment.getOrDefault(equipment.getId(), 0L),
                            occupiedAfter, startTime, endTime);
                });
    }

    /** 定时刷新租赁状态：审批订单到开始时间自动转租赁中，超过结束时间转逾期 */
    @Scheduled(fixedDelayString = "${app.order.status-refresh-interval:60000}")
    @Transactional(rollbackFor = Exception.class)
    public void refreshRentalStatuses() {
        LocalDateTime now = LocalDateTime.now(businessClock);

        List<Long> startedOrderIds = orderMapper.selectIdsByStatusAndStartTimeAtOrBefore(
                OrderStatusRules.PAID, now);
        for (Long orderId : startedOrderIds) {
            Order order = orderMapper.selectByIdForUpdate(orderId);
            if (order == null || !OrderStatusRules.canStartRental(order.getStatus())) {
                continue;
            }
            String nextStatus = order.getEndTime().isBefore(now)
                    ? OrderStatusRules.OVERDUE
                    : OrderStatusRules.RENTING;
            transitionOrder(orderId, OrderStatusRules.PAID, nextStatus);
            activateSchedules(orderId);
        }

        List<Long> expiredOrderIds = orderMapper.selectIdsByStatusAndEndTimeBefore(
                OrderStatusRules.RENTING, now);
        for (Long orderId : expiredOrderIds) {
            Order order = orderMapper.selectByIdForUpdate(orderId);
            if (order == null || !OrderStatusRules.canMarkOverdue(order.getStatus())) {
                continue;
            }
            transitionOrder(orderId, OrderStatusRules.RENTING, OrderStatusRules.OVERDUE);
        }
    }

    private void activateSchedules(Long orderId) {
        List<Schedule> schedules = scheduleService.list(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getOrderId, orderId));
        for (Schedule schedule : schedules) {
            scheduleService.activateSchedule(schedule.getId());
        }
    }

    /** 取消订单（校验归属） */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId, Long currentUserId) {
        Order order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!order.getUserId().equals(currentUserId)) {
            throw new BusinessException(403, "无权操作该订单");
        }
        if (!OrderStatusRules.canUserCancel(order.getStatus())) {
            String message = OrderStatusRules.PAID.equals(order.getStatus())
                    ? "已审批订单当前没有退款流程，不能由用户取消"
                    : "当前状态不允许取消";
            throw new BusinessException(409, message);
        }
        transitionOrder(orderId, OrderStatusRules.PENDING, OrderStatusRules.CANCELLED);
        cancelSchedules(orderId, order.getOrderNo());
    }

    /** 归还完成（校验归属） */
    @Transactional(rollbackFor = Exception.class)
    public void completeOrder(Long orderId, Long currentUserId) {
        Order order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!order.getUserId().equals(currentUserId)) {
            throw new BusinessException(403, "无权操作该订单");
        }
        if (!OrderStatusRules.canUserComplete(order.getStatus())) {
            throw new BusinessException(409, "当前状态不允许归还");
        }
        transitionOrder(orderId, order.getStatus(), OrderStatusRules.COMPLETED);
        completeSchedules(orderId);
    }

    /**
     * 管理员强制归还/完成：不校验订单归属，直接结束租赁中或已逾期订单，
     * 并把关联档期同步置为 COMPLETED 以释放人员与器材占用。
     */
    @Transactional(rollbackFor = Exception.class)
    public void adminCompleteOrder(Long orderId) {
        Order order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!OrderStatusRules.canAdminComplete(order.getStatus())) {
            throw new BusinessException(409, "只有租赁中或已逾期订单可以完成归还");
        }
        transitionOrder(orderId, order.getStatus(), OrderStatusRules.COMPLETED);
        completeSchedules(orderId);
    }

    private void completeSchedules(Long orderId) {
        List<Schedule> schedules = scheduleService.list(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getOrderId, orderId));
        for (Schedule schedule : schedules) {
            if ("BOOKED".equals(schedule.getStatus()) || "ACTIVE".equals(schedule.getStatus())) {
                scheduleService.completeSchedule(schedule.getId());
            }
        }
    }

    /** Admin 审批通过 */
    @Transactional(rollbackFor = Exception.class)
    public void approveOrder(Long orderId) {
        Order order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!OrderStatusRules.canAdminApprove(order.getStatus())) {
            throw new BusinessException(409, "只有待审核订单可以审批");
        }
        transitionOrder(orderId, OrderStatusRules.PENDING, OrderStatusRules.PAID);
    }

    /** Admin 拒绝订单 */
    @Transactional(rollbackFor = Exception.class)
    public void rejectOrder(Long orderId) {
        Order order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (!OrderStatusRules.canAdminReject(order.getStatus())) {
            throw new BusinessException(409, "只有待审核订单可以拒绝");
        }
        transitionOrder(orderId, OrderStatusRules.PENDING, OrderStatusRules.CANCELLED);
        cancelSchedules(orderId, order.getOrderNo());
    }

    /** 后台订单分页列表 */
    public Page<Order> getAdminPage(String status, int page, int size) {
        return getOrderPage(null, status, page, size);
    }

    /** 获取用户订单分页列表 */
    public Page<Order> getUserOrders(Long userId, String status, int page, int size) {
        return getOrderPage(userId, status, page, size);
    }

    /** 后台看板订单列表：与后台订单列表相同的类型、名称排序 */
    public List<Order> getRecentOrders(int limit) {
        int pageSize = Math.min(Math.max(1, limit), 100);
        Page<Order> page = new Page<>(1, pageSize, false);
        orderMapper.selectOrderPage(page, null, null);
        fillResourceSummaries(page.getRecords());
        return page.getRecords();
    }

    private Page<Order> getOrderPage(Long userId, String status, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String orderStatus = status == null || status.isBlank() ? null : status.trim();
        Page<Order> pageResult = new Page<>(currentPage, pageSize);
        orderMapper.selectOrderPage(pageResult, userId, orderStatus);
        fillResourceSummaries(pageResult.getRecords());
        return pageResult;
    }

    /** 补充列表展示所需的资源摘要，订单本身与明细均为快照读取 */
    private void fillResourceSummaries(List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            return;
        }
        List<Long> orderIds = orders.stream()
                .map(Order::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
        if (!orderIds.isEmpty()) {
            List<OrderItem> items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                    .in(OrderItem::getOrderId, orderIds)
                    .orderByAsc(OrderItem::getId));
            for (OrderItem item : items) {
                itemsByOrder.computeIfAbsent(item.getOrderId(), key -> new ArrayList<>()).add(item);
            }
        }
        for (Order order : orders) {
            List<Order.ResourceSummary> resources = itemsByOrder
                    .getOrDefault(order.getId(), List.of())
                    .stream()
                    .map(item -> new Order.ResourceSummary(
                            item.getResourceType(), resolveResourceName(item)))
                    .toList();
            order.setResources(resources);
            if (!resources.isEmpty()) {
                order.setPrimaryResourceType(resources.get(0).getResourceType());
                order.setPrimaryResourceName(resources.get(0).getResourceName());
            }
        }
    }

    private String resolveResourceName(OrderItem item) {
        if (item.getResourceName() != null && !item.getResourceName().isBlank()) {
            return item.getResourceName();
        }
        if (item.getEquipmentName() != null && !item.getEquipmentName().isBlank()) {
            return item.getEquipmentName();
        }
        return "";
    }

    /**
     * 近 N 天创建且已完成的订单，按 total_amount - discount_amount
     * 汇总租金及服务费应计额；押金和支付流水不参与该统计。
     */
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

    private List<NormalizedItem> normalizeItems(OrderRequest request) {
        List<NormalizedItem> items = new ArrayList<>();
        Set<ResourceKey> uniqueResources = new HashSet<>();
        Set<ResourceKey> requestedPersonnel = new HashSet<>();

        for (OrderRequest.OrderItemRequest item : request.getItems()) {
            ResourceType resourceType = resolveResourceType(item);
            Long resourceId = resolveResourceId(item, resourceType);
            int quantity = resolveQuantity(item, resourceType);
            ResourceKey key = new ResourceKey(resourceType, resourceId);
            uniqueResources.add(key);

            if (resourceType != ResourceType.EQUIPMENT && !requestedPersonnel.add(key)) {
                throw new BusinessException(409, "同一订单不能重复预约同一人员");
            }
            items.add(new NormalizedItem(resourceType, resourceId, quantity));
        }
        return items;
    }

    /**
     * Lock every distinct resource once using one stable order across all
     * requests. This prevents opposite multi-resource lock sequences from
     * deadlocking each other while preserving the original order-item order.
     */
    private LockedResources lockResources(List<NormalizedItem> items) {
        List<ResourceKey> lockOrder = items.stream()
                .map(item -> new ResourceKey(item.resourceType(), item.resourceId()))
                .distinct()
                .sorted(Comparator
                        .comparingInt((ResourceKey key) -> resourceTypeLockRank(key.resourceType()))
                        .thenComparing(ResourceKey::resourceId))
                .toList();

        Map<Long, Equipment> equipmentById = new HashMap<>();
        Map<ResourceKey, BookablePersonnel> personnelByKey = new HashMap<>();
        for (ResourceKey key : lockOrder) {
            switch (key.resourceType()) {
                case EQUIPMENT -> {
                    Equipment equipment = equipmentMapper.selectByIdForUpdate(key.resourceId());
                    if (equipment == null) {
                        throw new BusinessException(404, "器材不存在");
                    }
                    equipmentById.put(key.resourceId(), equipment);
                }
                case PHOTOGRAPHER, MAKEUP_ARTIST -> {
                    BookablePersonnel personnel = loadPersonnelForUpdate(
                            key.resourceType(), key.resourceId());
                    if (personnel == null) {
                        throw new BusinessException(404,
                                key.resourceType() == ResourceType.PHOTOGRAPHER
                                        ? "摄影师不存在"
                                        : "化妆师不存在");
                    }
                    personnelByKey.put(key, personnel);
                }
            }
        }
        return new LockedResources(equipmentById, personnelByKey);
    }

    private Map<Long, Long> validateEquipmentCapacities(
            List<NormalizedItem> items,
            Map<Long, Equipment> equipmentById,
            LocalDateTime startTime,
            LocalDateTime endTime) {
        Map<Long, Integer> requestedQuantities = new HashMap<>();
        Map<Long, Long> occupiedBeforeByEquipment = new HashMap<>();
        for (NormalizedItem item : items) {
            if (item.resourceType() == ResourceType.EQUIPMENT) {
                requestedQuantities.merge(item.resourceId(), item.quantity(), Integer::sum);
            }
        }

        for (Map.Entry<Long, Integer> entry : requestedQuantities.entrySet()) {
            Equipment equipment = equipmentById.get(entry.getKey());
            if (!"ON_SALE".equals(equipment.getStatus())) {
                throw new BusinessException(equipment.getName() + " 已下架或维修中");
            }
            int capacity = resolveEquipmentCapacity(equipment);
            long occupied = scheduleService.getEquipmentOccupiedQuantity(
                    equipment.getId(), startTime, endTime);
            occupiedBeforeByEquipment.put(equipment.getId(), occupied);
            int requested = entry.getValue();
            if (occupied + requested > capacity) {
                long remaining = Math.max(0, capacity - occupied);
                throw new BusinessException(409,
                        equipment.getName() + " 该时段库存不足，剩余 " + remaining
                                + "，本次需要 " + requested);
            }
        }
        return occupiedBeforeByEquipment;
    }

    private void cancelSchedules(Long orderId, String orderNo) {
        List<Schedule> schedules = scheduleService.list(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getOrderId, orderId));
        for (Schedule schedule : schedules) {
            String beforeStatus = schedule.getStatus();
            Long occupiedBefore = schedule.getResourceType() == ResourceType.EQUIPMENT.name()
                    ? scheduleService.getEquipmentOccupiedQuantity(
                            schedule.getResourceId(), schedule.getStartTime(), schedule.getEndTime())
                    : null;
            scheduleService.cancelSchedule(schedule.getId());
            if (!"CANCELLED".equals(beforeStatus)) {
                Long occupiedAfter = schedule.getResourceType() == ResourceType.EQUIPMENT.name()
                        ? scheduleService.getEquipmentOccupiedQuantity(
                                schedule.getResourceId(), schedule.getStartTime(), schedule.getEndTime())
                        : null;
                log.info("Equipment stock released: orderNo={}, scheduleId={}, resourceId={}, "
                                + "quantity={}, occupiedBefore={}, occupiedAfter={}, "
                                + "statusBefore={}, statusAfter={}",
                        orderNo, schedule.getId(), schedule.getResourceId(), schedule.getQuantity(),
                        occupiedBefore, occupiedAfter, beforeStatus, schedule.getStatus());
            }
        }
    }

    private void validatePersonnelAvailability(
            List<NormalizedItem> items,
            Map<ResourceKey, BookablePersonnel> personnelByKey,
            LocalDateTime startTime,
            LocalDateTime endTime) {
        Set<ResourceKey> personnelResources = new HashSet<>();
        for (NormalizedItem item : items) {
            if (item.resourceType() != ResourceType.EQUIPMENT) {
                personnelResources.add(new ResourceKey(item.resourceType(), item.resourceId()));
            }
        }

        for (ResourceKey key : personnelResources) {
            BookablePersonnel personnel = personnelByKey.get(key);
            if (!"AVAILABLE".equals(personnel.getStatus())) {
                throw new BusinessException(personnel.getName() + " 当前不可预约");
            }
            if (scheduleService.hasPersonnelConflict(
                    key.resourceType(), key.resourceId(), startTime, endTime)) {
                throw new BusinessException(409,
                        personnel.getName() + " 该时段已有预约，请更换时间");
            }
        }
    }

    private int resourceTypeLockRank(ResourceType resourceType) {
        return switch (resourceType) {
            case EQUIPMENT -> 0;
            case PHOTOGRAPHER -> 1;
            case MAKEUP_ARTIST -> 2;
        };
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

    private void transitionOrder(Long orderId, String expectedStatus, String nextStatus) {
        if (orderMapper.updateStatusIfCurrent(orderId, expectedStatus, nextStatus) != 1) {
            throw new BusinessException(409, "订单状态已变更，请刷新后重试");
        }
    }

    private record NormalizedItem(ResourceType resourceType, Long resourceId, int quantity) {
    }

    private record ResourceKey(ResourceType resourceType, Long resourceId) {
    }

    private record LockedResources(
            Map<Long, Equipment> equipmentById,
            Map<ResourceKey, BookablePersonnel> personnelByKey) {
    }
}
