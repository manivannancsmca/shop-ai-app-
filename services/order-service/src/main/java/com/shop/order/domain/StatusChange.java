package com.shop.order.domain;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

/** One step in the progress list of an order. */
@Embeddable
public record StatusChange(@Enumerated(EnumType.STRING) OrderStatus status, String note, Instant changedAt) {
}
