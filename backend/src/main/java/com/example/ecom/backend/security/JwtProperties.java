package com.example.ecom.backend.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /**
     * Secret key ký JWT HMAC-SHA256 (tối thiểu 32 bytes / 256 bits).
     */
    private String secret;

    /**
     * Thời hạn sống của Access Token (mặc định 1 giờ).
     */
    private Duration accessTokenTtl = Duration.ofHours(1);

    /**
     * Thời hạn sống của Refresh Token (mặc định 30 ngày).
     */
    private Duration refreshTokenTtl = Duration.ofDays(30);

    /**
     * Lịch cron dọn dẹp refresh token đã hết hạn hoặc bị thu hồi quá 7 ngày.
     */
    private String cleanupCron = "0 0 3 * * ?";
}
