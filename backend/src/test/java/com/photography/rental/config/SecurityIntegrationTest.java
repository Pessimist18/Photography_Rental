package com.photography.rental.config;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photography.rental.common.JwtAuthenticationFilter;
import com.photography.rental.common.JwtUtils;
import com.photography.rental.common.GlobalExceptionHandler;
import com.photography.rental.common.RestAccessDeniedHandler;
import com.photography.rental.common.RestAuthenticationEntryPoint;
import com.photography.rental.controller.AdminController;
import com.photography.rental.service.CategoryService;
import com.photography.rental.service.EquipmentService;
import com.photography.rental.service.OrderDetailService;
import com.photography.rental.service.OrderService;
import com.photography.rental.service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;

@WebMvcTest(
        controllers = {AdminController.class, SecurityIntegrationTest.TestIndexController.class},
        excludeAutoConfiguration = UserDetailsServiceAutoConfiguration.class
)
@ContextConfiguration(classes = {
        AdminController.class,
        SecurityIntegrationTest.TestIndexController.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SpaFallbackFilter.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.cors.allowed-origin-patterns=http://localhost:5173",
        "spring.mvc.throw-exception-if-no-handler-found=true"
})
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtUtils jwtUtils;

    @MockBean
    private UserService userService;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private CategoryService categoryService;

    @MockBean
    private OrderService orderService;

    @MockBean
    private OrderDetailService orderDetailService;

    @BeforeEach
    void setUp() {
        when(orderService.count()).thenReturn(1L);
        when(orderService.count(any(Wrapper.class))).thenReturn(1L);
        when(equipmentService.count()).thenReturn(1L);
        when(userService.count()).thenReturn(1L);
        when(orderService.page(any(Page.class), any(Wrapper.class))).thenReturn(new Page<>());
    }

    @Test
    void anonymousUserCannotAccessAdminApi() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("未登录或登录已过期"));
    }

    @Test
    void normalUserCannotAccessAdminApi() throws Exception {
        mockToken("user-token", "normal", "USER");

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("没有权限访问"));
    }

    @Test
    void anonymousUserCannotManageEquipmentOrCategories() throws Exception {
        mockMvc.perform(get("/api/admin/equipment/list"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/categories/list"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void normalUserCannotManageEquipmentOrCategories() throws Exception {
        mockToken("equipment-user-token", "normal", "USER");

        mockMvc.perform(get("/api/admin/equipment/list")
                        .header("Authorization", "Bearer equipment-user-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/admin/categories/list")
                        .header("Authorization", "Bearer equipment-user-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void adminCanAccessAdminApi() throws Exception {
        mockToken("admin-token", "admin", "ADMIN");

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void invalidTokenReturnsUnauthorizedJson() throws Exception {
        when(jwtUtils.parseToken("invalid-token")).thenThrow(new JwtException("invalid"));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("无效的登录凭证"));
    }

    @Test
    void expiredTokenReturnsUnauthorizedJson() throws Exception {
        when(jwtUtils.parseToken("expired-token"))
                .thenThrow(new ExpiredJwtException(null, null, "expired"));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer expired-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("登录已过期，请重新登录"));
    }

    @Test
    void disabledUserCannotAccessProtectedApi() throws Exception {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("disabled");
        when(jwtUtils.parseToken("disabled-token")).thenReturn(claims);
        when(userService.loadUserByUsername("disabled"))
                .thenThrow(new org.springframework.security.core.userdetails.UsernameNotFoundException("disabled"));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer disabled-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("账号不可用或登录已失效"));
    }

    @Test
    void frontendHistoryRoutesAreForwardedToIndex() throws Exception {
        for (String path : new String[]{"/", "/home", "/equipment", "/admin/orders"}) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(forwardedUrl("/index.html"));
        }
    }

    @Test
    void indexHtmlCanBeRequestedDirectly() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string("<html>test index</html>"));
    }

    @Test
    void unknownApiIsNotForwardedToIndex() throws Exception {
        mockToken("user-token", "normal", "USER");

        mockMvc.perform(get("/api/not-exists")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("资源不存在"));
    }

    private void mockToken(String token, String username, String role) {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(username);
        when(claims.get("userId", Long.class)).thenReturn(1L);
        when(jwtUtils.parseToken(token)).thenReturn(claims);

        UserDetails userDetails = User.withUsername(username)
                .password("unused")
                .roles(role)
                .build();
        when(userService.loadUserByUsername(username)).thenReturn(userDetails);
    }

    @RestController
    static class TestIndexController {

        @GetMapping("/index.html")
        String index() {
            return "<html>test index</html>";
        }
    }
}
