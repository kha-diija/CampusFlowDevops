package com.example.campusflow.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
        "CampusFlow-Test-Secret-Key-That-Is-At-Least-256-Bits-Long!", 3600000);

    @Test
    void generateAndValidateToken() {
        String token = jwtService.generateToken("admin@campusflow.ma", 1L, "ADMIN");

        assertTrue(jwtService.isTokenValid(token));
        assertEquals("admin@campusflow.ma", jwtService.extractEmail(token));
    }
}
