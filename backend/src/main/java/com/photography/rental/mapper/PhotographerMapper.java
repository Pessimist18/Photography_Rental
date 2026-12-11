package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.Photographer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PhotographerMapper extends BaseMapper<Photographer> {

    /** 锁定人员行，串行化同一摄影师的并发下单校验。 */
    @Select("SELECT * FROM photographer WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    Photographer selectByIdForUpdate(@Param("id") Long id);
}
