package com.shop.identity.api;

import java.time.Instant;

/** Only the name and the date. The private key never leaves this service. */
public record TokenKeyResponse(String id, Instant createdAt, boolean signsNewTokens) {
}
