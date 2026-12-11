package com.photography.rental.controller;

import com.photography.rental.common.GlobalExceptionHandler;
import com.photography.rental.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerValidationTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void rejectsBlankUsername() throws Exception {
        assertBadRequest("""
                {
                  "username": "   ",
                  "password": "password123"
                }
                """);
    }

    @Test
    void rejectsBlankPassword() throws Exception {
        assertBadRequest("""
                {
                  "username": "new_user",
                  "password": "      "
                }
                """);
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        assertBadRequest("""
                {
                  "username": "new_user",
                  "password": "password123",
                  "email": "invalid-email"
                }
                """);
    }

    private void assertBadRequest(String body) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());

        verifyNoInteractions(userService);
    }
}
