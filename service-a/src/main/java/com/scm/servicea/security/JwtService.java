package com.scm.servicea.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class JwtService {

    @Value("${jwt.secret:MySuperSecretKeyForSCM4254Assignment2026!}")
    private String secret;

    @Value("${jwt.issuer:scm-4254-auth}")
    private String expectedIssuer;

    @Value("${jwt.audience:scm-4254-api}")
    private String expectedAudience;

    public Claims validateAndParse(String token) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(expectedIssuer)
                .requireAudience(expectedAudience)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}