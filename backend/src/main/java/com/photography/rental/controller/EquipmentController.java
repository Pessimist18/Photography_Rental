package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.common.BusinessException;
import com.photography.rental.dto.EquipmentDailyAvailability;
import com.photography.rental.entity.Equipment;
import com.photography.rental.service.EquipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/equipment")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;

    @GetMapping("/list")
    public Result<List<Equipment>> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        if (keyword != null && !keyword.isBlank()) {
            return Result.success(equipmentService.searchByName(keyword, startTime, endTime));
        }
        return Result.success(equipmentService.listByCategory(categoryId, startTime, endTime));
    }

    @GetMapping("/{id}/availability")
    public Result<List<EquipmentDailyAvailability>> availability(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.success(equipmentService.getDailyAvailability(id, startDate, endDate));
    }

    @GetMapping("/{id}")
    public Result<Equipment> getById(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        Equipment eq = equipmentService.getById(id);
        if (eq == null) throw new BusinessException(404, "器材不存在");
        return Result.success(equipmentService
                .listByCategory(eq.getCategoryId(), startTime, endTime)
                .stream()
                .filter(item -> item.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new BusinessException(404, "器材不存在")));
    }
}
