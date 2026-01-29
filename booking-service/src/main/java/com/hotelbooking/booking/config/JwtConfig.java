package com.hotelbooking.booking.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class JwtConfig implements JwtDecoder {
    
    @Value("${jwt.secret:mySecretKeyForHotelBookingSystemThatIsAtLeast256BitsLongForHS256Algorithm}")
    private String secret;
    
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    
    @Override
    public Jwt decode(String token) throws JwtException {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            
            Instant issuedAt = claims.getIssuedAt().toInstant();
            Instant expiresAt = claims.getExpiration().toInstant();
            
            return Jwt.withTokenValue(token)
                    .header("alg", "HS256")
                    .claim("username", claims.get("username"))
                    .claim("role", claims.get("role"))
                    .issuedAt(issuedAt)
                    .expiresAt(expiresAt)
                    .build();
        } catch (Exception e) {
            throw new JwtException("Invalid JWT token", e);
        }
    }
}
