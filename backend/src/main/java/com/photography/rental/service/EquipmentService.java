package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.EquipmentCreateRequest;
import com.photography.rental.dto.EquipmentDailyAvailability;
import com.photography.rental.dto.EquipmentUpdateRequest;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.Category;
import com.photography.rental.entity.Schedule;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.ScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class EquipmentService extends ServiceImpl<EquipmentMapper, Equipment> {

    private static final Set<String> VALID_STATUSES = Set.of("ON_SALE", "OFF_SALE", "MAINTENANCE");
    private static final int DEFAULT_AVAILABILITY_DAYS = 7;
    private static final int MAX_DAILY_AVAILABILITY_DAYS = 62;

    private final ScheduleMapper scheduleMapper;
    private final CategoryService categoryService;
    private final Clock businessClock;

    /** 按分类查询所有上架器材 */
    public List<Equipment> listByCategory(Long categoryId) {
        return listByCategory(categoryId, null, null);
    }

    /** 按分类查询所有上架器材，并返回指定租期的最低可用量 */
    public List<Equipment> listByCategory(
            Long categoryId, LocalDateTime availabilityStart, LocalDateTime availabilityEnd) {
        List<Equipment> equipment = this.list(new LambdaQueryWrapper<Equipment>()
                .eq(categoryId != null, Equipment::getCategoryId, categoryId)
                .eq(Equipment::getStatus, "ON_SALE")
                .orderByAsc(Equipment::getDailyPrice));
        return applyAvailability(sortByCategoryOrder(equipment), availabilityStart, availabilityEnd);
    }

    /** 按名称模糊搜索 */
    public List<Equipment> searchByName(String keyword) {
        return searchByName(keyword, null, null);
    }

    /** 按名称模糊搜索，并返回指定租期的最低可用量 */
    public List<Equipment> searchByName(
            String keyword, LocalDateTime availabilityStart, LocalDateTime availabilityEnd) {
        List<Equipment> equipment = this.list(new LambdaQueryWrapper<Equipment>()
                .like(Equipment::getName, keyword)
                .eq(Equipment::getStatus, "ON_SALE"));
        return applyAvailability(sortByCategoryOrder(equipment), availabilityStart, availabilityEnd);
    }

    private List<Equipment> sortByCategoryOrder(List<Equipment> equipment) {
        Map<Long, Integer> categoryOrder = new HashMap<>();
        categoryService.list(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId))
                .forEach(category -> categoryOrder.put(category.getId(), categoryOrder.size()));

        return equipment.stream()
                .sorted(Comparator.comparing(item ->
                        categoryOrder.getOrDefault(item.getCategoryId(), Integer.MAX_VALUE)))
                .toList();
    }

    /** 后台器材分页列表 */
    public Page<Equipment> getAdminPage(String keyword, int page, int size) {
        return getAdminPage(keyword, page, size, null, null);
    }

    /** 后台器材分页列表，并返回指定租期的最低可用量 */
    public Page<Equipment> getAdminPage(
            String keyword,
            int page,
            int size,
            LocalDateTime availabilityStart,
            LocalDateTime availabilityEnd) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String searchKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        Page<Equipment> result = this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<Equipment>()
                .like(searchKeyword != null, Equipment::getName, searchKeyword)
                .orderByDesc(Equipment::getCreatedAt));
        List<Equipment> records = result.getRecords();
        applyAvailability(records, availabilityStart, availabilityEnd);
        return result;
    }

    private List<Equipment> applyAvailability(
            List<Equipment> equipment,
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd) {
        AvailabilityPeriod period = resolveAvailabilityPeriod(requestedStart, requestedEnd);
        return equipment.stream()
                .map(item -> withAvailability(item, period))
                .toList();
    }

    private AvailabilityPeriod resolveAvailabilityPeriod(
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd) {
        LocalDateTime now = LocalDateTime.now(businessClock).truncatedTo(ChronoUnit.HOURS);
        LocalDateTime start = requestedStart == null ? now : requestedStart;
        LocalDateTime end = requestedEnd == null
                ? start.plusDays(DEFAULT_AVAILABILITY_DAYS)
                : requestedEnd;
        if (!start.isBefore(end)) {
            throw new BusinessException(400, "库存统计开始时间必须早于结束时间");
        }
        return new AvailabilityPeriod(start, end);
    }

    private Equipment withAvailability(Equipment equipment, AvailabilityPeriod period) {
        int capacity = resolveCapacity(equipment);
        long occupiedPeak = peakOccupiedQuantity(
                scheduleMapper.selectEquipmentCapacityPeriodsBetween(
                        equipment.getId(), period.start(), period.end()),
                period.start(),
                period.end());
        int available = Math.max(0, capacity - Math.toIntExact(occupiedPeak));

        equipment.setStock(Math.max(0, equipment.getStock() == null ? capacity : equipment.getStock()));
        equipment.setCapacityStock(capacity);
        equipment.setAvailableStock(available);
        equipment.setStockPeriodStart(period.start());
        equipment.setStockPeriodEnd(period.end());
        return equipment;
    }

    private int resolveCapacity(Equipment equipment) {
        Integer capacity = equipment.getAvailableStock();
        if (capacity == null) {
            capacity = equipment.getStock();
        }
        if (capacity == null || capacity < 0) {
            capacity = 0;
        }
        return capacity;
    }

    /** 修改器材状态 */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, String status) {
        if (!VALID_STATUSES.contains(status)) {
            throw new BusinessException(400, "器材状态不合法");
        }
        Equipment equipment = baseMapper.selectByIdForUpdate(id);
        if (equipment == null) {
            throw new BusinessException(404, "器材不存在");
        }
        equipment.setStatus(status);
        baseMapper.updateById(equipment);
    }

    @Transactional(rollbackFor = Exception.class)
    public Equipment createEquipment(EquipmentCreateRequest request) {
        validateCategory(request.getCategoryId());

        Equipment equipment = new Equipment();
        applyBasicFields(
                equipment,
                request.getCategoryId(),
                request.getName(),
                request.getBrand(),
                request.getModel(),
                request.getDescription(),
                request.getDailyPrice(),
                request.getDeposit(),
                request.getStatus()
        );
        equipment.setStock(request.getStock());
        equipment.setAvailableStock(request.getStock());
        equipment.setImages("[]");
        baseMapper.insert(equipment);
        return equipment;
    }

    @Transactional(rollbackFor = Exception.class)
    public Equipment updateEquipment(Long id, EquipmentUpdateRequest request) {
        Equipment equipment = baseMapper.selectByIdForUpdate(id);
        if (equipment == null) {
            throw new BusinessException(404, "器材不存在");
        }
        validateCategory(request.getCategoryId());
        applyBasicFields(
                equipment,
                request.getCategoryId(),
                request.getName(),
                request.getBrand(),
                request.getModel(),
                request.getDescription(),
                request.getDailyPrice(),
                request.getDeposit(),
                request.getStatus()
        );
        baseMapper.updateById(equipment);
        return equipment;
    }

    @Transactional(rollbackFor = Exception.class)
    public Equipment adjustStock(Long id, int newStock) {
        if (newStock < 0) {
            throw new BusinessException(400, "库存不能为负数");
        }
        Equipment equipment = baseMapper.selectByIdForUpdate(id);
        if (equipment == null) {
            throw new BusinessException(404, "器材不存在");
        }

        long occupiedPeak = peakOccupiedQuantity(
                scheduleMapper.selectEquipmentCapacityPeriods(id));
        if (newStock < occupiedPeak) {
            throw new BusinessException(
                    409,
                    "库存不能低于当前有效预约占用峰值 " + occupiedPeak
            );
        }

        equipment.setStock(newStock);
        equipment.setAvailableStock(newStock);
        baseMapper.updateById(equipment);
        return equipment;
    }

    long peakOccupiedQuantity(List<Schedule> periods) {
        return peakOccupiedQuantity(periods, null, null);
    }

    long peakOccupiedQuantity(List<Schedule> periods, LocalDateTime startTime, LocalDateTime endTime) {
        List<CapacityEvent> events = periods.stream()
                .flatMap(period -> {
                    int quantity = period.getQuantity() == null ? 1 : period.getQuantity();
                    LocalDateTime from = startTime == null || period.getStartTime().isAfter(startTime)
                            ? period.getStartTime()
                            : startTime;
                    LocalDateTime to = endTime == null || period.getEndTime().isBefore(endTime)
                            ? period.getEndTime()
                            : endTime;
                    return Stream.of(
                            new CapacityEvent(from, quantity),
                            new CapacityEvent(to, -quantity)
                    );
                })
                .sorted(Comparator
                        .comparing(CapacityEvent::time)
                        .thenComparingInt(CapacityEvent::delta))
                .toList();

        long running = 0;
        long peak = 0;
        for (CapacityEvent event : events) {
            running += event.delta();
            peak = Math.max(peak, running);
        }
        return peak;
    }

    /**
     * 按自然日返回 [startDate, endDate] 内每天的可用量。
     * 每一天按半开区间 [d 00:00, d+1 00:00) 求峰值占用，并复用 peakOccupiedQuantity。
     */
    public List<EquipmentDailyAvailability> getDailyAvailability(
            Long id, LocalDate startDate, LocalDate endDate) {
        validateAvailabilityRange(startDate, endDate);
        Equipment equipment = getById(id);
        if (equipment == null) {
            throw new BusinessException(404, "器材不存在");
        }
        if (!"ON_SALE".equals(equipment.getStatus())) {
            throw new BusinessException(400, "器材当前不可预约");
        }
        LocalDateTime rangeStart = startDate.atStartOfDay();
        LocalDateTime rangeEnd = endDate.plusDays(1).atStartOfDay();
        List<Schedule> periods = scheduleMapper
                .selectEquipmentCapacityPeriodsBetween(id, rangeStart, rangeEnd);
        return buildDailyAvailability(equipment, startDate, endDate, periods);
    }

    private void validateAvailabilityRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BusinessException(400, "请提供开始日期与结束日期");
        }
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(400, "结束日期不能早于开始日期");
        }
        if (ChronoUnit.DAYS.between(startDate, endDate) + 1 > MAX_DAILY_AVAILABILITY_DAYS) {
            throw new BusinessException(400, "查询日期跨度不能超过 " + MAX_DAILY_AVAILABILITY_DAYS + " 天");
        }
    }

    List<EquipmentDailyAvailability> buildDailyAvailability(
            Equipment equipment,
            LocalDate startDate,
            LocalDate endDate,
            List<Schedule> periods) {
        int capacity = resolveCapacity(equipment);
        List<Schedule> safePeriods = periods == null ? List.of() : periods;
        List<EquipmentDailyAvailability> result = new ArrayList<>();
        for (LocalDate day = startDate; !day.isAfter(endDate); day = day.plusDays(1)) {
            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime dayEnd = day.plusDays(1).atStartOfDay();
            List<Schedule> overlapping = safePeriods.stream()
                    .filter(period -> period.getStartTime() != null && period.getEndTime() != null)
                    .filter(period -> period.getStartTime().isBefore(dayEnd)
                            && period.getEndTime().isAfter(dayStart))
                    .toList();
            long peak = peakOccupiedQuantity(overlapping, dayStart, dayEnd);
            int available = (int) Math.max(0L, capacity - peak);
            String status;
            if (available <= 0) {
                status = "UNAVAILABLE";
            } else if (available >= capacity) {
                status = "AVAILABLE";
            } else {
                status = "PARTIAL";
            }
            result.add(new EquipmentDailyAvailability(
                    day.format(DateTimeFormatter.ISO_LOCAL_DATE), capacity, available, status));
        }
        return result;
    }

    private void validateCategory(Long categoryId) {
        if (categoryId == null
                || categoryService.selectByIdForUpdate(categoryId) == null) {
            throw new BusinessException(404, "器材分类不存在");
        }
    }

    private void applyBasicFields(
            Equipment equipment,
            Long categoryId,
            String name,
            String brand,
            String model,
            String description,
            BigDecimal dailyPrice,
            BigDecimal deposit,
            String status) {
        equipment.setCategoryId(categoryId);
        equipment.setName(name == null ? null : name.trim());
        equipment.setBrand(brand == null ? null : brand.trim());
        equipment.setModel(model == null ? null : model.trim());
        equipment.setDescription(description);
        equipment.setDailyPrice(dailyPrice);
        equipment.setDeposit(deposit);
        equipment.setStatus(status == null ? "ON_SALE" : status);
    }

    private record CapacityEvent(LocalDateTime time, int delta) {
    }

    private record AvailabilityPeriod(LocalDateTime start, LocalDateTime end) {
    }
}
