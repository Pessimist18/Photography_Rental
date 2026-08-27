package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.Schedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ScheduleMapper extends BaseMapper<Schedule> {

    /**
     * 查指定器材在 [startTime, endTime] 区间内所有冲突的档期
     * 冲突条件：新订单的 [startTime, endTime] 与已有档期存在重叠
     * 重叠公式：已有.start < 新.end AND 已有.end > 新.start
     */
    @Select("SELECT * FROM schedule " +
            "WHERE equipment_id = #{equipmentId} " +
            "AND status IN ('BOOKED', 'ACTIVE') " +
            "AND start_time < #{endTime} " +
            "AND end_time > #{startTime}")
    List<Schedule> findConflicts(
            @Param("equipmentId") Long equipmentId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}