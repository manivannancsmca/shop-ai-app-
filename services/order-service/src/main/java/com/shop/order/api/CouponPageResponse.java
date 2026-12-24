package com.shop.order.api;

import java.util.List;

public record CouponPageResponse(List<CouponResponse> coupons, int page, int size, long total) {
}
