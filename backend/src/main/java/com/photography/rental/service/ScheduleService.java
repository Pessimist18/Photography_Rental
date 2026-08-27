package com.photography.rental.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.Equipment;
import com.photography.rental.entity.Schedule;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.ScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ScheduleService extends ServiceImpl<ScheduleMapper, Schedule> {

    private final EquipmentMapper equipmentMapper;

    /**
     * 核心方法：检查档期冲突
     * 返回冲突的档期列表，如果为空则无冲突
     */
    public List<Schedule> checkConflict(Long equipmentId, LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime.isAfter(endTime) || startTime.isEqual(endTime)) {
            throw new BusinessException("开始时间必须早于结束时间");
        }
        return this.baseMapper.findConflicts(equipmentId, startTime, endTime);
    }

    /**
     * 创建档期记录（下单时调用）
     */
    public Schedule createSchedule(Long equipmentId, Long orderId, LocalDateTime startTime, LocalDateTime endTime) {
        Schedule schedule = new Schedule();
        schedule.setEquipmentId(equipmentId);
        schedule.setOrderId(orderId);
        schedule.setStartTime(startTime);
        schedule.setEndTime(endTime);
        schedule.setStatus("BOOKED");
        this.save(schedule);

        // 扣减可用库存
        Equipment equipment = equipmentMapper.selectById(equipmentId);
        if (equipment != null) {
            equipment.setAvailableStock(equipment.getAvailableStock() - 1);
            equipmentMapper.updateById(equipment);
        }
        return schedule;
    }

    /**
     * 归还完成：更新档期状态为 COMPLETED，恢复库存
     */
    public void completeSchedule(Long scheduleId) {
        Schedule schedule = this.getById(scheduleId);
        if (schedule == null) {
            throw new BusinessException(404, "档期记录不存在");
        }
        schedule.setStatus("COMPLETED");
        this.updateById(schedule);

        // 恢复库存
        Equipment equipment = equipmentMapper.selectById(schedule.getEquipmentId());
        if (equipment != null) {
            equipment.setAvailableStock(equipment.getAvailableStock() + 1);
            equipmentMapper.updateById(equipment);
        }
    }

    /**
     * 取消订单：更新档期状态为 CANCELLED，恢复库存
     */
    public void cancelSchedule(Long scheduleId) {
        Schedule schedule = this.getById(scheduleId);
        if (schedule == null) {
            throw new BusinessException(404, "档期记录不存在");
        }
        schedule.setStatus("CANCELLED");
        this.updateById(schedule);

        // 恢复库存
        Equipment equipment = equipmentMapper.selectById(schedule.getEquipmentId());
        if (equipment != null) {
            equipment.setAvailableStock(equipment.getAvailableStock() + 1);
            equipmentMapper.updateById(equipment);
        }
    }
}