package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.Photographer;
import com.photography.rental.mapper.PhotographerMapper;
import com.photography.rental.mapper.ScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PhotographerService extends ServiceImpl<PhotographerMapper, Photographer> {

    private static final Set<String> VALID_STATUSES = Set.of("AVAILABLE", "UNAVAILABLE");
    private final ScheduleMapper scheduleMapper;

    public List<Photographer> listAvailable(String keyword) {
        String searchKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return this.list(new LambdaQueryWrapper<Photographer>()
                .eq(Photographer::getStatus, "AVAILABLE")
                .like(searchKeyword != null, Photographer::getName, searchKeyword)
                .orderByAsc(Photographer::getDailyPrice));
    }

    public Page<Photographer> getAdminPage(String keyword, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String searchKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<Photographer>()
                .like(searchKeyword != null, Photographer::getName, searchKeyword)
                .orderByDesc(Photographer::getCreatedAt));
    }

    public Photographer create(Photographer photographer) {
        normalizeAndValidate(photographer);
        photographer.setId(null);
        photographer.setStatus(photographer.getStatus() == null ? "AVAILABLE" : photographer.getStatus());
        this.save(photographer);
        return photographer;
    }

    public void update(Long id, Photographer photographer) {
        if (this.getById(id) == null) {
            throw new BusinessException(404, "摄影师不存在");
        }
        normalizeAndValidate(photographer);
        photographer.setId(id);
        this.updateById(photographer);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Photographer photographer = this.baseMapper.selectByIdForUpdate(id);
        if (photographer == null) {
            throw new BusinessException(404, "摄影师不存在");
        }
        if (scheduleMapper.countActivePersonnelSchedules("PHOTOGRAPHER", id) > 0) {
            throw new BusinessException(409,
                    "该摄影师存在未完成预约，请先完成或取消关联的租赁中/已逾期订单");
        }
        this.removeById(id);
    }

    private void normalizeAndValidate(Photographer photographer) {
        if (photographer.getName() == null || photographer.getName().isBlank()) {
            throw new BusinessException(400, "摄影师姓名不能为空");
        }
        if (photographer.getDailyPrice() == null || photographer.getDailyPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "摄影师日服务费不能为空且不能小于0");
        }
        if (photographer.getDeposit() == null) {
            photographer.setDeposit(BigDecimal.ZERO);
        }
        if (photographer.getStatus() != null && !VALID_STATUSES.contains(photographer.getStatus())) {
            throw new BusinessException(400, "摄影师状态不合法");
        }
    }
}
