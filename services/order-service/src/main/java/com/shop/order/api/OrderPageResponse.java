package com.shop.order.api;

import java.util.List;

public record OrderPageResponse(List<OrderResponse> orders, int page, int size, long total) {
}
