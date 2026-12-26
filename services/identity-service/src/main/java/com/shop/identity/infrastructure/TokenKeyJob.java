package com.shop.identity.infrastructure;

import com.shop.identity.application.TokenKeys;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/** Makes a new token key every 90 days, and removes the keys that nobody needs any more. */
@Component
public class TokenKeyJob {

    private final TokenKeys tokenKeys;

    public TokenKeyJob(TokenKeys tokenKeys) {
        this.tokenKeys = tokenKeys;
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    public void changeOldKeys() {
        tokenKeys.changeOldKeys(Instant.now());
    }
}
