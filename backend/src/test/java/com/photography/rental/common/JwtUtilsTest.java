package com.photography.rental.common;

import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilsTest {

    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "secret", "0123456789abcdef0123456789abcdef");
        ReflectionTestUtils.setField(jwtUtils, "expiration", 60_000L);
    }

    @Test
    void rejectsMalformedToken() {
        assertFalse(jwtUtils.validateToken("not-a-jwt"));
        assertThrows(Exception.class, () -> jwtUtils.parseToken("not-a-jwt"));
    }

    @Test
    void rejectsExpiredToken() {
        ReflectionTestUtils.setField(jwtUtils, "expiration", -1_000L);
        String expiredToken = jwtUtils.generateToken(1L, "expired_user", "USER");

        assertFalse(jwtUtils.validateToken(expiredToken));
        assertThrows(ExpiredJwtException.class, () -> jwtUtils.parseToken(expiredToken));
    }

    @Test
    void acceptsValidToken() {
        String token = jwtUtils.generateToken(1L, "valid_user", "USER");

        assertTrue(jwtUtils.validateToken(token));
        assertTrue(jwtUtils.parseToken(token).getExpiration().getTime() > System.currentTimeMillis());
        assertEquals(1L, jwtUtils.parseToken(token).get("userId", Long.class));
        assertEquals("valid_user", jwtUtils.parseToken(token).getSubject());
    }
}
