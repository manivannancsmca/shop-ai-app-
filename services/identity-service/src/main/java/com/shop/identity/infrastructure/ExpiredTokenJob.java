package com.shop.identity.infrastructure;

import com.shop.identity.application.RefreshTokenRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Deletes old refresh tokens, so the table does not grow forever. */
@Component
public class ExpiredTokenJob {

    private final RefreshTokenRepository refreshTokenRepository;

    public ExpiredTokenJob(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Scheduled(cron = "0 0 3 * * *") // every day at 03:00
    @Transactional
    public void deleteExpiredTokens() {
        refreshTokenRepository.deleteExpiredBefore(Instant.now());
    }
}
