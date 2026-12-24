package com.shop.assistant.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;

/** Every customer has a number of tokens for each day. A token is a piece of a word, about four letters. */
@Service
public class AllowanceService {

    private static final ZoneId SHOP_TIME = ZoneId.of("Asia/Kolkata");

    private final StringRedisTemplate redis;
    private final long tokensPerDay;

    public AllowanceService(StringRedisTemplate redis, @Value("${assistant.tokens-per-day}") long tokensPerDay) {
        this.redis = redis;
        this.tokensPerDay = tokensPerDay;
    }

    public void check(String customerId) {
        if (getUsedTokens(customerId) >= tokensPerDay) {
            throw new LimitReachedException("ALLOWANCE_USED",
                    "You used all your questions for today. You can ask again after midnight.");
        }
    }

    /** We know the number only after the answer, so the last question of a day can go a little over the limit. */
    public void addUsedTokens(String customerId, long tokens) {
        redis.opsForValue().increment(key(customerId), tokens);
        redis.expire(key(customerId), Duration.ofDays(2));
    }

    public int getUsedPercent(String customerId) {
        return (int) Math.min(100, getUsedTokens(customerId) * 100 / tokensPerDay);
    }

    private long getUsedTokens(String customerId) {
        String tokens = redis.opsForValue().get(key(customerId));
        return tokens == null ? 0 : Long.parseLong(tokens);
    }

    /** The date is part of the key, so every day starts with zero. */
    private String key(String customerId) {
        return "ai-tokens:" + customerId + ":" + LocalDate.now(SHOP_TIME);
    }
}
