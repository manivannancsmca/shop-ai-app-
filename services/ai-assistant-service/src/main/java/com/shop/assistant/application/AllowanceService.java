package com.shop.assistant.application;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Every customer has a number of tokens for each day. A token is a piece of a word, about four letters.
 * Guests have less, and we count them with their internet address. Somebody can have many addresses, so there is
 * also a limit for all guests together. Else they could use the money for a day, and Kadai stops for customers too.
 */
@Service
public class AllowanceService {

    private static final ZoneId SHOP_TIME = ZoneId.of("Asia/Kolkata");
    private static final int GUEST_PART = 5; // a guest has a fifth of the tokens of a customer
    private static final int ALL_GUESTS = 10; // all guests together have as much as 10 customers
    private static final String ALL_GUESTS_ID = "guests";

    private final StringRedisTemplate redis;
    private final SettingsService settingsService;

    public AllowanceService(StringRedisTemplate redis, SettingsService settingsService) {
        this.redis = redis;
        this.settingsService = settingsService;
    }

    public void check(Customer customer) {
        if (getUsedPercent(customer) < 100) {
            return;
        }
        if (customer.isGuest()) {
            throw new LimitReachedException("GUEST_ALLOWANCE_USED",
                    "The questions for guests are used up for today. Please sign in to ask more.");
        }
        throw new LimitReachedException("ALLOWANCE_USED",
                "You used all your questions for today. You can ask again after midnight.");
    }

    /** We know the number only after the answer, so the last question of a day can go a little over the limit. */
    public void addUsedTokens(Customer customer, long tokens) {
        add(getCounter(customer), tokens);
        if (customer.isGuest()) {
            add(ALL_GUESTS_ID, tokens);
        }
    }

    public int getUsedPercent(Customer customer) {
        long tokensPerDay = settingsService.get().tokensPerCustomer();
        if (!customer.isGuest()) {
            return getPercent(getCounter(customer), tokensPerDay);
        }
        return Math.max(getPercent(getCounter(customer), tokensPerDay / GUEST_PART),
                getPercent(ALL_GUESTS_ID, tokensPerDay * ALL_GUESTS));
    }

    private int getPercent(String counter, long tokensPerDay) {
        String tokens = redis.opsForValue().get(key(counter));
        return tokens == null ? 0 : (int) Math.min(100, Long.parseLong(tokens) * 100 / tokensPerDay);
    }

    private void add(String counter, long tokens) {
        redis.opsForValue().increment(key(counter), tokens);
        redis.expire(key(counter), Duration.ofDays(2));
    }

    private static String getCounter(Customer customer) {
        return customer.isGuest() ? "guest-" + customer.guestAddress() : customer.id();
    }

    /** The date is part of the key, so every day starts with zero. */
    private String key(String counter) {
        return "ai-tokens:" + counter + ":" + LocalDate.now(SHOP_TIME);
    }
}
