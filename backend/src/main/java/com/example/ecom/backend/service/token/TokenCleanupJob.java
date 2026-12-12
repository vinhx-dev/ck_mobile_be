package com.example.ecom.backend.service.token;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenCleanupJob {

    private final TokenService tokenService;

    @Scheduled(cron = "${app.jwt.cleanup-cron:0 0 3 * * ?}")
    public void cleanupTokens() {
        log.info("Bắt đầu job định kỳ dọn dẹp refresh token hết hạn và thu hồi...");
        int count = tokenService.cleanupExpiredAndRevokedTokens();
        log.info("Hoàn tất job định kỳ: đã dọn dẹp {} token.", count);
    }
}
