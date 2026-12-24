package com.shop.order.api;

import java.time.Instant;
import java.util.List;

/** The returns of one order. returnUntil is null if the order is not delivered. */
public record OrderReturnsResponse(Instant returnUntil, List<ReturnResponse> returns) {
}
