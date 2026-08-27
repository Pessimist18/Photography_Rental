package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /** 近N天已完成订单的日收入趋势 */
    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') as date, " +
            "SUM(actual_amount) as revenue " +
            "FROM `order` " +
            "WHERE created_at >= DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "AND status = 'COMPLETED' " +
            "GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d') " +
            "ORDER BY date ASC")
    List<Map<String, Object>> selectRevenueTrend(int days);

    /** 订单状态分布 */
    @Select("SELECT status, COUNT(*) as count FROM `order` GROUP BY status")
    List<Map<String, Object>> selectStatusDistribution();
}