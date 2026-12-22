package com.example.xiaoyuanwaimai.security.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置（application.yml jwt 前缀）
 * NFR-05 / D-05：HS256，sub=userId，claims: role，有效期 24h 等
 */
@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /** 签名密钥（HS256，长度 ≥32 字节），生产环境通过环境变量注入 */
    private String secret;

    /** token 有效期（毫秒），默认 24h */
    private Long expireMs = 86400000L;

    /** 请求头名称，默认 Authorization */
    private String header = "Authorization";

    /** token 前缀，默认 Bearer */
    private String prefix = "Bearer";
}