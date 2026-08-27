package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.entity.Equipment;
import com.photography.rental.mapper.EquipmentMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EquipmentService extends ServiceImpl<EquipmentMapper, Equipment> {

    /** 按分类查询所有上架器材 */
    public List<Equipment> listByCategory(Long categoryId) {
        return this.list(new LambdaQueryWrapper<Equipment>()
                .eq(categoryId != null, Equipment::getCategoryId, categoryId)
                .eq(Equipment::getStatus, "ON_SALE")
                .orderByAsc(Equipment::getDailyPrice));
    }

    /** 按名称模糊搜索 */
    public List<Equipment> searchByName(String keyword) {
        return this.list(new LambdaQueryWrapper<Equipment>()
                .like(Equipment::getName, keyword)
                .eq(Equipment::getStatus, "ON_SALE"));
    }
}