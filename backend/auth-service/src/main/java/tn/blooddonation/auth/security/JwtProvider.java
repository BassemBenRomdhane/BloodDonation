package tn.blooddonation.auth.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.blooddonation.common.enums.Role;

/** Issues the JWT. It is verified by the API gateway with the same secret. */
@Component
public class JwtProvider {
    private final SecretKey key;
    private final long expirationMs;
    private final long refreshExpirationMs;

    public JwtProvider(@Value("${app.jwt.secret}") String secret,
                       @Value("${app.jwt.expiration-minutes}") long minutes,
                       @Value("${app.jwt.refresh-expiration-days:7}") long refreshDays) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes");
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = minutes * 60_000L;
        this.refreshExpirationMs = refreshDays * 24L * 3_600_000L;
    }

    public String generateToken(Long id, Role role) {
        Date now = new Date();
        return Jwts.builder().subject(String.valueOf(id)).claim("role", role.name()).claim("typ", "access")
                .issuedAt(now).expiration(new Date(now.getTime() + expirationMs))
                .signWith(key).compact();
    }

    /** Long-lived token that can only be exchanged for a new pair at POST /api/auth/refresh (the gateway refuses it elsewhere). */
    public String generateRefreshToken(Long id) {
        Date now = new Date();
        return Jwts.builder().subject(String.valueOf(id)).claim("typ", "refresh")
                .issuedAt(now).expiration(new Date(now.getTime() + refreshExpirationMs))
                .signWith(key).compact();
    }

    /** @return the user id of a valid, unexpired refresh token, or null */
    public Long refreshUserId(String token) {
        try {
            var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            if (!"refresh".equals(claims.get("typ", String.class))) return null;
            return Long.valueOf(claims.getSubject());
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
