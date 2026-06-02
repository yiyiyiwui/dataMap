package com.chinadata.security;

import com.chinadata.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtUtil {

    private final AppProperties props;
    private SecretKey key;

    @PostConstruct
    public void init() {
        String s = props.getSecurity().getJwt().getSecret();
        if (s == null || s.length() < 32) {
            s = "china-data-default-secret-padding-padding-padding";
        }
        this.key = Keys.hmacShaKeyFor(s.getBytes(StandardCharsets.UTF_8));
    }

    public String sign(Long uid, String username, String role) {
        long now = System.currentTimeMillis();
        long expSec = props.getSecurity().getJwt().getExpireSeconds();
        return Jwts.builder()
                .subject(String.valueOf(uid))
                .claim("username", username)
                .claim("role", role)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expSec * 1000))
                .signWith(key)
                .compact();
    }

    public Long parseUserId(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            return Long.parseLong(c.getSubject());
        } catch (Exception e) {
            log.debug("[jwt] parse fail: {}", e.toString());
            return null;
        }
    }
}
