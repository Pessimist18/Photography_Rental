package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.JwtUtils;
import com.photography.rental.dto.LoginRequest;
import com.photography.rental.dto.LoginResponse;
import com.photography.rental.dto.RegisterRequest;
import com.photography.rental.entity.User;
import com.photography.rental.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService extends ServiceImpl<UserMapper, User> implements UserDetailsService {

    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder;

    /**
     * 登录：校验密码，生成JWT Token
     */
    public LoginResponse login(LoginRequest request) {
        User user = this.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole());

        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());
        return response;
    }

    /**
     * 注册：密码加密后存入数据库
     */
    public void register(RegisterRequest request) {
        validateRegistration(request);
        String username = request.getUsername();
        long count = this.count(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (count > 0) {
            throw new BusinessException(409, "用户名已存在");
        }
        User user = request.toUser();
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        try {
            this.save(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, "用户名已存在");
        }
    }

    /**
     * Spring Security 登录验证和 JWT 请求校验时使用，返回用户详情
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = this.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new UsernameNotFoundException("账号已被禁用: " + username);
        }
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole())
                .build();
    }

    /** 后台用户分页列表 */
    public Page<User> getAdminPage(String keyword, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);
        String searchKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return this.page(new Page<>(currentPage, pageSize), new LambdaQueryWrapper<User>()
                .like(searchKeyword != null, User::getUsername, searchKeyword)
                .orderByDesc(User::getCreatedAt));
    }

    /**
     * 获取当前用户信息
     */
    public User getCurrentUser(Long userId) {
        User user = this.getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setPassword(null);
        return user;
    }

    private void validateRegistration(RegisterRequest request) {
        if (request == null) {
            throw new BusinessException(400, "注册请求不能为空");
        }
        String username = request.getUsername();
        if (username == null || username.isBlank()) {
            throw new BusinessException(400, "用户名不能为空");
        }
        if (username.length() < 3 || username.length() > 50) {
            throw new BusinessException(400, "用户名长度必须为3-50个字符");
        }
        String password = request.getPassword();
        if (password == null || password.isBlank()) {
            throw new BusinessException(400, "密码不能为空");
        }
        if (password.length() < 6 || password.length() > 72) {
            throw new BusinessException(400, "密码长度必须为6-72个字符");
        }
    }
}
