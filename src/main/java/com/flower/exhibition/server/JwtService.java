package com.flower.exhibition.server;

import com.flower.exhibition.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expiryMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiry-minutes}") long expiryMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiryMinutes = expiryMinutes;
    }

    public String generate(String email, Role role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(email)                                   // "who"
                .claim("role", role.name())                       // "what they can do"
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiryMinutes * 60_000))
                .signWith(key)                                    // HS256 signature
                .compact();                                       // build the string
    }

    // NEW: verifies signature + expiry, returns the payload or empty if anything is wrong
    public Optional<Claims> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    // NEW: small helpers so the filter doesn't deal with raw claim names
    public String getEmail(Claims claims) {
        return claims.getSubject();
    }
    public Role getRole(Claims claims) {
        return Role.valueOf(claims.get("role", String.class));
    }

}
