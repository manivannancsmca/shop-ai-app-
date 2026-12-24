package com.shop.identity.api;

import com.shop.identity.domain.User;

import java.time.Instant;

/** For admins only. createdAt is null for very old accounts, blockedAt is null if the customer is not blocked. */
public record CustomerResponse(
        String id,
        String email,
        String fullName,
        Instant createdAt,
        Instant blockedAt,
        String blockReason,
        long version) {

    public static CustomerResponse from(User user) {
        return new CustomerResponse(user.getId(), user.getEmail(), user.getFullName(), user.getCreatedAt(),
                user.getBlockedAt(), user.getBlockReason(), user.getVersion());
    }
}
