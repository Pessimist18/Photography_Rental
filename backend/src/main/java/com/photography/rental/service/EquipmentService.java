package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.Equipment;
import com.photography.rental.mapper.EquipmentMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class EquipmentService extends ServiceImpl<EquipmentMapper, Equipment> {

    private static final Set<String> VALID_STATUSES = Set.of("ON_SALE", "OFF_SALE", "MAINTENANCE");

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

    /** 后台器材分页列表 */
    public Page<Equipment> getAdminPage(String keyword, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String searchKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<Equipment>()
                .like(searchKeyword != null, Equipment::getName, searchKeyword)
                .orderByDesc(Equipment::getCreatedAt));
    }

    /** 修改器材状态 */
    public void updateStatus(Long id, String status) {
        if (!VALID_STATUSES.contains(status)) {
            throw new BusinessException(400, "器材状态不合法");
        }
        Equipment equipment = this.getById(id);
        if (equipment == null) {
            throw new BusinessException(404, "器材不存在");
        }
        equipment.setStatus(status);
        this.updateById(equipment);
    }
}
