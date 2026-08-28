package com.photography.rental.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.entity.MaintenanceRecord;
import com.photography.rental.mapper.MaintenanceRecordMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class MaintenanceRecordService extends ServiceImpl<MaintenanceRecordMapper, MaintenanceRecord> {

    /** 按器材ID查询维保记录 */
    public List<MaintenanceRecord> listBYEquipment(Long equipmentID) {
        return this.list(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MaintenanceRecord>()
                .eq(MaintenanceRecord::getEquipmentId, equipmentID)
                .orderByDesc(MaintenanceRecord::getCreatedAt));
    }

    /** 创建维保记录 */
    public MaintenanceRecord createRecord(MaintenanceRecord record) {
        if (record.getCost() == null) {
            record.setCost(BigDecimal.ZERO);
        }
        if (record.getStatus() == null) {
            record.setStatus("PENDING");
        }
        this.save(record);
        return record;
    }

    /** 更新维保状态 */
    public void updateStatus(Long id, String newStatus) {
        MaintenanceRecord record = this.getById(id);
        if (record == null) {
            throw new BusinessException(404,"维保记录不存在");
        }
        record.setStatus(newStatus);
        this.updateById(record);
    }
}
