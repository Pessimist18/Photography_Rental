package com.photography.rental.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void rejectsEmptyUsername() {
        RegisterRequest request = validRequest();
        request.setUsername("   ");

        assertViolationMessage(request, "用户名不能为空");
    }

    @Test
    void rejectsEmptyPassword() {
        RegisterRequest request = validRequest();
        request.setPassword("      ");

        assertViolationMessage(request, "密码不能为空");
    }

    @Test
    void rejectsInvalidEmail() {
        RegisterRequest request = validRequest();
        request.setEmail("not-an-email");

        assertViolationMessage(request, "邮箱格式不正确");
    }

    @Test
    void rejectsInvalidPhone() {
        RegisterRequest request = validRequest();
        request.setPhone("12345");

        assertViolationMessage(request, "手机号格式不正确");
    }

    @Test
    void trimsOptionalTextFieldsAndDefaultsRoleToUser() {
        RegisterRequest request = validRequest();
        request.setUsername("  new_user  ");
        request.setRealName("  张三  ");
        request.setPhone("  13800138000  ");
        request.setEmail("  user@example.com  ");

        assertTrue(validator.validate(request).isEmpty());
        assertEquals("new_user", request.getUsername());
        assertEquals("张三", request.getRealName());
        assertEquals("USER", request.toUser().getRole());
        assertEquals(1, request.toUser().getStatus());
    }

    private RegisterRequest validRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("new_user");
        request.setPassword("password123");
        request.setRealName("张三");
        request.setPhone("13800138000");
        request.setEmail("user@example.com");
        return request;
    }

    private void assertViolationMessage(RegisterRequest request, String expectedMessage) {
        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(request);
        assertTrue(violations.stream().anyMatch(v -> expectedMessage.equals(v.getMessage())));
    }
}
