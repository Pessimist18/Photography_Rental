package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.entity.Equipment;
import com.photography.rental.service.EquipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/equipment")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;

    @GetMapping("/list")
    public Result<List<Equipment>> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            return Result.success(equipmentService.searchByName(keyword));
        }
        return Result.success(equipmentService.listByCategory(categoryId));
    }

    @GetMapping("/{id}")
    public Result<Equipment> getById(@PathVariable Long id) {
        Equipment eq = equipmentService.getById(id);
        if (eq == null) return Result.error(404, "器材不存在");
        return Result.success(eq);
    }
}