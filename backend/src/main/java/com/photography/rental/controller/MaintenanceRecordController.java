package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.entity.MaintenanceRecord;
import com.photography.rental.service.MaintenanceRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/maintenance")
@RequiredArgsConstructor
public class MaintenanceRecordController {

    private final MaintenanceRecordService maintenanceRecordService;

    @GetMapping("/list")
    public Result<List<MaintenanceRecord>> list(
            @RequestParam(required = false) Long equipmentId) {
        if (equipmentId != null) {
            return Result.success(maintenanceRecordService.listBYEquipment(equipmentId));
        }
        return Result.success(maintenanceRecordService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MaintenanceRecord>()
                        .orderByDesc(MaintenanceRecord::getCreatedAt)));
    }

    @PostMapping("/create")
    public Result<MaintenanceRecord> create(@RequestBody MaintenanceRecord record) {
        return Result.success(maintenanceRecordService.createRecord(record));
    }

    @PutMapping("/status/{id}")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestParam String status) {
        maintenanceRecordService.updateStatus(id, status);
        return Result.success();
    }
}

