package com.photography.rental.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        Claims claims;
        try {
            claims = jwtUtils.parseToken(token);
        } catch (ExpiredJwtException e) {
            request.setAttribute(RestAuthenticationEntryPoint.MESSAGE_ATTRIBUTE, "登录已过期，请重新登录");
            authenticationEntryPoint.commence(request, response,
                    new org.springframework.security.authentication.InsufficientAuthenticationException("Token expired"));
            return;
        } catch (JwtException | IllegalArgumentException e) {
            request.setAttribute(RestAuthenticationEntryPoint.MESSAGE_ATTRIBUTE, "无效的登录凭证");
            authenticationEntryPoint.commence(request, response,
                    new org.springframework.security.authentication.InsufficientAuthenticationException("Invalid token"));
            return;
        }

        Long userId = claims.get("userId", Long.class);
        String username = claims.getSubject();

        UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException e) {
            request.setAttribute(RestAuthenticationEntryPoint.MESSAGE_ATTRIBUTE, "账号不可用或登录已失效");
            authenticationEntryPoint.commence(request, response,
                    new org.springframework.security.authentication.InsufficientAuthenticationException("User unavailable"));
            return;
        }

        if (!userDetails.isEnabled()) {
            request.setAttribute(RestAuthenticationEntryPoint.MESSAGE_ATTRIBUTE, "账号不可用或登录已失效");
            authenticationEntryPoint.commence(request, response,
                    new org.springframework.security.authentication.InsufficientAuthenticationException("User disabled"));
            return;
        }

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(username, null, userDetails.getAuthorities());
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);

        // 把 userId 和 role 放到请求属性里，Controller 可以直接取
        request.setAttribute("userId", userId);
        if (userDetails.getAuthorities() != null && !userDetails.getAuthorities().isEmpty()) {
            String authority = userDetails.getAuthorities().iterator().next().getAuthority();
            request.setAttribute("role", authority.startsWith("ROLE_") ? authority.substring(5) : authority);
        }

        filterChain.doFilter(request, response);
    }
}
