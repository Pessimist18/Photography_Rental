package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.photography.rental.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    @Select("SELECT * FROM category WHERE id = #{id} FOR UPDATE")
    Category selectByIdForUpdate(@Param("id") Long id);
}
