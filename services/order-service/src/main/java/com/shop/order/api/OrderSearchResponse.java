package com.shop.order.api;

import java.util.List;

/** hasMore: there are more orders than the total, because the search stops at 1000. */
public record OrderSearchResponse(List<OrderResponse> orders, int page, int size, int total, boolean hasMore) {
}
