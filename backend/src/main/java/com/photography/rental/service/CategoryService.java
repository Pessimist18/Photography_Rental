package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.CategoryRequest;
import com.photography.rental.entity.Category;
import com.photography.rental.entity.Equipment;
import com.photography.rental.mapper.CategoryMapper;
import com.photography.rental.mapper.EquipmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoryService extends ServiceImpl<CategoryMapper, Category> {

    private final EquipmentMapper equipmentMapper;

    @Transactional(rollbackFor = Exception.class)
    public Category createCategory(CategoryRequest request) {
        Category category = new Category();
        applyFields(category, request);
        baseMapper.insert(category);
        return category;
    }

    @Transactional(rollbackFor = Exception.class)
    public Category updateCategory(Long id, CategoryRequest request) {
        Category category = baseMapper.selectByIdForUpdate(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        applyFields(category, request);
        baseMapper.updateById(category);
        return category;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        Category category = baseMapper.selectByIdForUpdate(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        long referenced = equipmentMapper.selectCount(
                new LambdaQueryWrapper<Equipment>().eq(Equipment::getCategoryId, id));
        if (referenced > 0) {
            throw new BusinessException(409, "该分类仍被器材引用，不能删除");
        }
        baseMapper.deleteById(id);
    }

    public Category selectByIdForUpdate(Long id) {
        return baseMapper.selectByIdForUpdate(id);
    }

    private void applyFields(Category category, CategoryRequest request) {
        category.setName(request.getName());
        category.setIcon(request.getIcon());
        category.setSort(request.getSort() == null ? 0 : request.getSort());
    }
}
