package com.example.xiaoyuanwaimai.security.util;

import com.example.xiaoyuanwaimai.security.config.JwtProperties;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具（jjwt 0.12.x，NFR-05 / D-05）
 * HS256 签名，sub=userId，claims: nickname/role
 */
@Component
public class JwtUtil {

    private static final String CLAIM_NICKNAME = "nickname";
    private static final String CLAIM_ROLE = "role";

    private final JwtProperties jwtProperties;
    private final SecretKey secretKey;

    public JwtUtil(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.secretKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /** 签发 Token：sub=userId，claims: nickname/role，有效期 expireMs */
    public String generateToken(LoginUser loginUser) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.getExpireMs());
        return Jwts.builder()
                .subject(String.valueOf(loginUser.getUserId()))
                .claim(CLAIM_NICKNAME, loginUser.getNickname())
                .claim(CLAIM_ROLE, loginUser.getRole())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析 Token；签名/过期/格式非法时返回 null（由拦截器统一转 401）
     */
    public LoginUser parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            LoginUser loginUser = new LoginUser();
            loginUser.setUserId(Long.valueOf(claims.getSubject()));
            loginUser.setNickname(claims.get(CLAIM_NICKNAME, String.class));
            loginUser.setRole(claims.get(CLAIM_ROLE, String.class));
            return loginUser;
        } catch (Exception e) {
            return null;
        }
    }

    /** 从请求头原始值提取 Bearer token，格式非法返回 null */
    public String extractToken(String headerValue) {
        if (headerValue == null || headerValue.isBlank()) {
            return null;
        }
        String prefix = jwtProperties.getPrefix();
        if (!headerValue.startsWith(prefix + " ")) {
            return null;
        }
        return headerValue.substring(prefix.length() + 1).trim();
    }
}