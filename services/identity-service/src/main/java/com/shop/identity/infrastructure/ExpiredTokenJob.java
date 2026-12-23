package com.shop.identity.infrastructure;

import com.shop.identity.application.PasswordResetTokenRepository;
import com.shop.identity.application.RefreshTokenRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Deletes old tokens, so the tables do not grow forever. */
@Component
public class ExpiredTokenJob {

    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    public ExpiredTokenJob(RefreshTokenRepository refreshTokenRepository,
                           PasswordResetTokenRepository passwordResetTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Scheduled(cron = "0 0 3 * * *") // every day at 03:00
    @Transactional
    public void deleteExpiredTokens() {
        refreshTokenRepository.deleteExpiredBefore(Instant.now());
        passwordResetTokenRepository.deleteExpiredBefore(Instant.now());
    }
}
