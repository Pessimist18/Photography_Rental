package com.photography.rental.config;

import com.photography.rental.common.GlobalExceptionHandler;
import com.photography.rental.common.JwtAuthenticationFilter;
import com.photography.rental.common.JwtUtils;
import com.photography.rental.common.RestAccessDeniedHandler;
import com.photography.rental.common.RestAuthenticationEntryPoint;
import com.photography.rental.controller.AdminMakeupArtistController;
import com.photography.rental.controller.AdminPhotographerController;
import com.photography.rental.service.MakeupArtistService;
import com.photography.rental.service.PhotographerService;
import com.photography.rental.service.UserService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {
                AdminPhotographerController.class,
                AdminMakeupArtistController.class
        },
        excludeAutoConfiguration = UserDetailsServiceAutoConfiguration.class
)
@ContextConfiguration(classes = {
        AdminPhotographerController.class,
        AdminMakeupArtistController.class,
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
class Phase4AdminDeletionSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtUtils jwtUtils;

    @MockBean
    private UserService userService;

    @MockBean
    private PhotographerService photographerService;

    @MockBean
    private MakeupArtistService makeupArtistService;

    @Test
    void normalUserCannotDeletePersonnel() throws Exception {
        mockToken("user-token", "normal", "USER");

        mockMvc.perform(delete("/api/admin/photographers/7")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(delete("/api/admin/makeup-artists/8")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void anonymousUserCannotDeletePersonnel() throws Exception {
        mockMvc.perform(delete("/api/admin/photographers/7"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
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
}
