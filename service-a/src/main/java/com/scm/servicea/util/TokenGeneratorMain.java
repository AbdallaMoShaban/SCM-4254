package com.scm.servicea.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.util.Date;

public class TokenGeneratorMain {
    public static void main(String[] args) {
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isBlank()) {
            System.err.println("ERROR: Set JWT_SECRET environment variable first!");
            System.exit(1);
        }
        var key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        long now = System.currentTimeMillis();

        String userToken = Jwts.builder()
                .subject("student-user")
                .issuer("scm-4254-auth")
                .audience().add("scm-4254-api").and()
                .claim("role", "USER")
                .issuedAt(new Date(now))
                .expiration(new Date(now + 3600_000))
                .signWith(key)
                .compact();

        String adminToken = Jwts.builder()
                .subject("admin-user")
                .issuer("scm-4254-auth")
                .audience().add("scm-4254-api").and()
                .claim("role", "ADMIN")
                .issuedAt(new Date(now))
                .expiration(new Date(now + 3600_000))
                .signWith(key)
                .compact();

        System.out.println("USER_TOKEN=" + userToken);
        System.out.println("ADMIN_TOKEN=" + adminToken);
    }
}