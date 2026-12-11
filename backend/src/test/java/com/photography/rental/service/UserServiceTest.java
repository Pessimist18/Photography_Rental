package com.photography.rental.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.photography.rental.common.BusinessException;
import com.photography.rental.common.JwtUtils;
import com.photography.rental.dto.RegisterRequest;
import com.photography.rental.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private JwtUtils jwtUtils;

    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userService = spy(new UserService(jwtUtils, passwordEncoder));
    }

    @Test
    void registeredUserIsAlwaysNormalUserWithBcryptPassword() {
        doReturn(0L).when(userService).count(any(Wrapper.class));
        doReturn(true).when(userService).save(any(User.class));
        RegisterRequest request = validRequest();

        userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("USER", saved.getRole());
        assertEquals(1, saved.getStatus());
        assertNotEquals(request.getPassword(), saved.getPassword());
        assertTrue(passwordEncoder.matches(request.getPassword(), saved.getPassword()));
    }

    @Test
    void duplicateUsernameReturnsConflict() {
        doReturn(1L).when(userService).count(any(Wrapper.class));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.register(validRequest()));

        assertEquals(409, exception.getCode());
        assertEquals("用户名已存在", exception.getMessage());
        verify(userService, never()).save(any(User.class));
    }

    @Test
    void blankPasswordIsRejectedBeforePersistence() {
        RegisterRequest request = validRequest();
        request.setPassword("      ");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.register(request));

        assertEquals(400, exception.getCode());
        assertEquals("密码不能为空", exception.getMessage());
        verify(userService, never()).count(any(Wrapper.class));
        verify(userService, never()).save(any(User.class));
    }

    private RegisterRequest validRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("normal_user");
        request.setPassword("password123");
        request.setRealName("普通用户");
        request.setPhone("13800138000");
        request.setEmail("normal@example.com");
        return request;
    }
}
