package com.photography.rental.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.ResourceType;
import com.photography.rental.entity.Schedule;
import com.photography.rental.mapper.ScheduleMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ScheduleService extends ServiceImpl<ScheduleMapper, Schedule> {

    /**
     * 器材档期校验使用库存占用总量，而不是“存在任一条预约即冲突”。
     */
    public long getEquipmentOccupiedQuantity(Long equipmentId, LocalDateTime startTime, LocalDateTime endTime) {
        validateTimeRange(startTime, endTime);
        return this.baseMapper.sumEquipmentOccupiedQuantity(equipmentId, startTime, endTime);
    }

    /**
     * 摄影师/化妆师按独占档期判断：任意有效重叠预约都视为冲突。
     */
    public boolean hasPersonnelConflict(
            ResourceType resourceType, Long resourceId, LocalDateTime startTime, LocalDateTime endTime) {
        validateTimeRange(startTime, endTime);
        return this.baseMapper.countPersonnelConflicts(
                resourceType.name(), resourceId, startTime, endTime) > 0;
    }

    /**
     * 创建一条档期记录。器材记录 quantity 占用数量，人员记录 quantity 固定为 1。
     */
    public Schedule createSchedule(
            ResourceType resourceType,
            Long resourceId,
            int quantity,
            Long orderId,
            LocalDateTime startTime,
            LocalDateTime endTime) {
        if (quantity < 1) {
            throw new BusinessException(400, "预约数量至少为1");
        }
        validateTimeRange(startTime, endTime);

        Schedule schedule = new Schedule();
        schedule.setEquipmentId(resourceType == ResourceType.EQUIPMENT ? resourceId : null);
        schedule.setResourceType(resourceType.name());
        schedule.setResourceId(resourceId);
        schedule.setQuantity(quantity);
        schedule.setOrderId(orderId);
        schedule.setStartTime(startTime);
        schedule.setEndTime(endTime);
        schedule.setStatus("BOOKED");
        this.save(schedule);
        return schedule;
    }

    /**
     * 归还完成：更新档期状态为 COMPLETED。库存按时间段动态计算，不再增减 availableStock。
     */
    public void completeSchedule(Long scheduleId) {
        if (this.baseMapper.updateActiveStatus(scheduleId, "COMPLETED") != 1) {
            throw new BusinessException(409, "档期状态已变更，请刷新后重试");
        }
    }

    /**
     * 取消订单：更新档期状态为 CANCELLED。有效档期减少后，时段占用总量自动下降。
     */
    public void cancelSchedule(Long scheduleId) {
        if (this.baseMapper.updateActiveStatus(scheduleId, "CANCELLED") != 1) {
            throw new BusinessException(409, "档期状态已变更，请刷新后重试");
        }
    }

    public void activateSchedule(Long scheduleId) {
        this.baseMapper.activateIfBooked(scheduleId);
    }

    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (!startTime.isBefore(endTime)) {
            throw new BusinessException(400, "开始时间必须早于结束时间");
        }
    }
}
