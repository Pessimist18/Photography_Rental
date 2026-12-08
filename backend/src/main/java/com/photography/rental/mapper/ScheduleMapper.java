package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.Schedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface ScheduleMapper extends BaseMapper<Schedule> {

    /**
     * 器材按库存容量预约：汇总目标时段内所有有效档期的占用数量。
     * 状态仅统计 BOOKED / ACTIVE，时间按半开区间重叠判断。
     */
    @Select("SELECT COALESCE(SUM(quantity), 0) FROM schedule " +
            "WHERE resource_type = 'EQUIPMENT' " +
            "AND resource_id = #{equipmentId} " +
            "AND status IN ('BOOKED', 'ACTIVE') " +
            "AND start_time < #{endTime} " +
            "AND end_time > #{startTime}")
    long sumEquipmentOccupiedQuantity(
            @Param("equipmentId") Long equipmentId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * 摄影师/化妆师为独占资源：目标时段存在任意有效重叠档期即冲突。
     */
    @Select("SELECT COUNT(1) FROM schedule " +
            "WHERE resource_type = #{resourceType} " +
            "AND resource_id = #{resourceId} " +
            "AND status IN ('BOOKED', 'ACTIVE') " +
            "AND start_time < #{endTime} " +
            "AND end_time > #{startTime}")
    long countPersonnelConflicts(
            @Param("resourceType") String resourceType,
            @Param("resourceId") Long resourceId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}
