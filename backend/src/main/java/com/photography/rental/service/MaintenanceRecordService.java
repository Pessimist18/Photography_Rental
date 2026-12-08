package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.MaintenanceRecord;
import com.photography.rental.mapper.EquipmentMapper;
import com.photography.rental.mapper.MaintenanceRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MaintenanceRecordService extends ServiceImpl<MaintenanceRecordMapper, MaintenanceRecord> {

    private static final Set<String> VALID_TYPES = Set.of("DAMAGE", "REPAIR", "INSPECTION");
    private static final Map<String, String> ALLOWED_TRANSITIONS = Map.of(
            "PENDING", "IN_PROGRESS",
            "IN_PROGRESS", "COMPLETED"
    );

    private final EquipmentMapper equipmentMapper;

    /** 按器材ID查询维保记录 */
    public Page<MaintenanceRecord> getAdminPage(Long equipmentId, String status, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String recordStatus = status == null || status.isBlank() ? null : status.trim();
        return this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<MaintenanceRecord>()
                .eq(equipmentId != null, MaintenanceRecord::getEquipmentId, equipmentId)
                .eq(recordStatus != null, MaintenanceRecord::getStatus, recordStatus)
                .orderByDesc(MaintenanceRecord::getCreatedAt));
    }

    /** 创建维保记录 */
    public MaintenanceRecord createRecord(MaintenanceRecord record, Long createdBy) {
        if (record.getEquipmentId() == null || equipmentMapper.selectById(record.getEquipmentId()) == null) {
            throw new BusinessException(400, "器材不存在");
        }
        if (record.getType() == null || !VALID_TYPES.contains(record.getType())) {
            throw new BusinessException(400, "维保类型不合法");
        }
        if (record.getCost() != null && record.getCost().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "维保费用不能小于0");
        }

        record.setId(null);
        record.setCost(record.getCost() == null ? BigDecimal.ZERO : record.getCost());
        record.setStatus("PENDING");
        record.setCreatedBy(createdBy);
        this.save(record);
        return record;
    }

    /** 更新维保状态 */
    public void updateStatus(Long id, String newStatus) {
        MaintenanceRecord record = this.getById(id);
        if (record == null) {
            throw new BusinessException(404, "维保记录不存在");
        }
        String allowedStatus = ALLOWED_TRANSITIONS.get(record.getStatus());
        if (allowedStatus == null || !allowedStatus.equals(newStatus)) {
            throw new BusinessException(400, "当前维保状态不允许变更为 " + newStatus);
        }
        record.setStatus(newStatus);
        this.updateById(record);
    }
}
