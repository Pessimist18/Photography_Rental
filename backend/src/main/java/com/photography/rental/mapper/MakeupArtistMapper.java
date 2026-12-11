package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.MakeupArtist;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MakeupArtistMapper extends BaseMapper<MakeupArtist> {

    /** 锁定人员行，串行化同一化妆师的并发下单校验。 */
    @Select("SELECT * FROM makeup_artist WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    MakeupArtist selectByIdForUpdate(@Param("id") Long id);
}
