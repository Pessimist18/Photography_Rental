package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /** 热门器材 TopN */
    @Select("SELECT equipment_name, SUM(quantity) as total_rent " +
            "FROM order_item " +
            "WHERE resource_type = 'EQUIPMENT' " +
            "GROUP BY equipment_id, equipment_name " +
            "ORDER BY total_rent DESC " +
            "LIMIT #{limit}")
    List<Map<String, Object>> selectHotEquipment(int limit);
}
