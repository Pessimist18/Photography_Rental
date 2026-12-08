package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.Equipment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EquipmentMapper extends BaseMapper<Equipment> {

    /** 锁定器材行，避免并发下单同时通过库存校验。 */
    @Select("SELECT * FROM equipment WHERE id = #{id} FOR UPDATE")
    Equipment selectByIdForUpdate(@Param("id") Long id);
}
