package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.Schedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ScheduleMapper extends BaseMapper<Schedule> {

    @Select("SELECT * FROM schedule WHERE id = #{id} FOR UPDATE")
    Schedule selectByIdForUpdate(@Param("id") Long id);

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

    @Select("SELECT * FROM schedule " +
            "WHERE resource_type = 'EQUIPMENT' AND resource_id = #{equipmentId} " +
            "AND status IN ('BOOKED', 'ACTIVE') " +
            "ORDER BY start_time ASC, id ASC")
    List<Schedule> selectEquipmentCapacityPeriods(@Param("equipmentId") Long equipmentId);

    @Select("SELECT * FROM schedule " +
            "WHERE resource_type = 'EQUIPMENT' AND resource_id = #{equipmentId} " +
            "AND status IN ('BOOKED', 'ACTIVE') " +
            "AND start_time < #{endTime} " +
            "AND end_time > #{startTime} " +
            "ORDER BY start_time ASC, id ASC")
    List<Schedule> selectEquipmentCapacityPeriodsBetween(
            @Param("equipmentId") Long equipmentId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    /**
     * 人员删除前校验：仅统计仍会占用人员的有效档期。
     * 关联订单已是 COMPLETED / CANCELLED 的历史档期（即使状态因旧数据未同步）
     * 不再阻止删除；租赁中/已逾期/待审核等订单仍视为未完成预约。
     */
    @Select("SELECT COUNT(1) FROM schedule s " +
            "LEFT JOIN `order` o ON o.id = s.order_id " +
            "WHERE s.resource_type = #{resourceType} AND s.resource_id = #{resourceId} " +
            "AND s.status IN ('BOOKED', 'ACTIVE') " +
            "AND (o.id IS NULL OR o.status NOT IN ('COMPLETED', 'CANCELLED'))")
    long countActivePersonnelSchedules(
            @Param("resourceType") String resourceType,
            @Param("resourceId") Long resourceId
    );

    @Update("UPDATE schedule SET status = #{nextStatus} " +
            "WHERE id = #{id} AND status IN ('BOOKED', 'ACTIVE')")
    int updateActiveStatus(
            @Param("id") Long id,
            @Param("nextStatus") String nextStatus
    );

    @Update("UPDATE schedule SET status = 'ACTIVE' WHERE id = #{id} AND status = 'BOOKED'")
    int activateIfBooked(@Param("id") Long id);
}
