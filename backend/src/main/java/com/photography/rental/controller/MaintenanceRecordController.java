package com.photography.rental.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.PageResult;
import com.photography.rental.common.Result;
import com.photography.rental.common.SecurityContextHelper;
import com.photography.rental.entity.MaintenanceRecord;
import com.photography.rental.entity.User;
import com.photography.rental.service.MaintenanceRecordService;
import com.photography.rental.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/maintenance")
@RequiredArgsConstructor
public class MaintenanceRecordController {

    private final MaintenanceRecordService maintenanceRecordService;
    private final UserService userService;

    @GetMapping("/list")
    public Result<PageResult<MaintenanceRecord>> list(
            @RequestParam(required = false) Long equipmentId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(PageResult.from(
                maintenanceRecordService.getAdminPage(equipmentId, status, page, size)));
    }

    @PostMapping("/create")
    public Result<MaintenanceRecord> create(@RequestBody MaintenanceRecord record) {
        return Result.success(maintenanceRecordService.createRecord(record, getCurrentUserId()));
    }

    @PutMapping("/status/{id}")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestParam String status) {
        maintenanceRecordService.updateStatus(id, status);
        return Result.success();
    }

    private Long getCurrentUserId() {
        String username = SecurityContextHelper.getCurrentUsername();
        if (username == null) {
            throw new BusinessException(401, "未登录");
        }
        User user = userService.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(401, "登录用户不存在");
        }
        return user.getId();
    }
}
