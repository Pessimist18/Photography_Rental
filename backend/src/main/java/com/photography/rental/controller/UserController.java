package com.photography.rental.controller;

import com.photography.rental.common.Result;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.SecurityContextHelper;
import com.photography.rental.entity.User;
import com.photography.rental.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/info")
    public Result<User> getUserInfo() {
        String username = SecurityContextHelper.getCurrentUsername();
        if (username == null) throw new BusinessException(401, "未登录");
        User user = userService.getOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) throw new BusinessException(404, "用户不存在");
        user.setPassword(null);
        return Result.success(user);
    }
}
