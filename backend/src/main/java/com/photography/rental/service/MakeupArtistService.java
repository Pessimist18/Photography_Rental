package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.MakeupArtist;
import com.photography.rental.mapper.MakeupArtistMapper;
import com.photography.rental.mapper.ScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MakeupArtistService extends ServiceImpl<MakeupArtistMapper, MakeupArtist> {

    private static final Set<String> VALID_STATUSES = Set.of("AVAILABLE", "UNAVAILABLE");
    private final ScheduleMapper scheduleMapper;

    public List<MakeupArtist> listAvailable(String keyword) {
        String searchKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return this.list(new LambdaQueryWrapper<MakeupArtist>()
                .eq(MakeupArtist::getStatus, "AVAILABLE")
                .like(searchKeyword != null, MakeupArtist::getName, searchKeyword)
                .orderByAsc(MakeupArtist::getDailyPrice));
    }

    public Page<MakeupArtist> getAdminPage(String keyword, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String searchKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<MakeupArtist>()
                .like(searchKeyword != null, MakeupArtist::getName, searchKeyword)
                .orderByDesc(MakeupArtist::getCreatedAt));
    }

    public MakeupArtist create(MakeupArtist makeupArtist) {
        normalizeAndValidate(makeupArtist);
        makeupArtist.setId(null);
        makeupArtist.setStatus(makeupArtist.getStatus() == null ? "AVAILABLE" : makeupArtist.getStatus());
        this.save(makeupArtist);
        return makeupArtist;
    }

    public void update(Long id, MakeupArtist makeupArtist) {
        if (this.getById(id) == null) {
            throw new BusinessException(404, "化妆师不存在");
        }
        normalizeAndValidate(makeupArtist);
        makeupArtist.setId(id);
        this.updateById(makeupArtist);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        MakeupArtist makeupArtist = this.baseMapper.selectByIdForUpdate(id);
        if (makeupArtist == null) {
            throw new BusinessException(404, "化妆师不存在");
        }
        if (scheduleMapper.countActivePersonnelSchedules("MAKEUP_ARTIST", id) > 0) {
            throw new BusinessException(409,
                    "该化妆师存在未完成预约，请先完成或取消关联的租赁中/已逾期订单");
        }
        this.removeById(id);
    }

    private void normalizeAndValidate(MakeupArtist makeupArtist) {
        if (makeupArtist.getName() == null || makeupArtist.getName().isBlank()) {
            throw new BusinessException(400, "化妆师姓名不能为空");
        }
        if (makeupArtist.getDailyPrice() == null || makeupArtist.getDailyPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "化妆师日服务费不能为空且不能小于0");
        }
        if (makeupArtist.getDeposit() == null) {
            makeupArtist.setDeposit(BigDecimal.ZERO);
        }
        if (makeupArtist.getStatus() != null && !VALID_STATUSES.contains(makeupArtist.getStatus())) {
            throw new BusinessException(400, "化妆师状态不合法");
        }
    }
}
