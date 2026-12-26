package com.shop.order.application;

import java.math.BigDecimal;

/**
 * category is null if the coupon is for all products. percent or amount is null.
 * total: what the customer pays with the coupon.
 */
public record CouponPreview(String code, String category, Integer percent, BigDecimal amount, BigDecimal discount,
                            BigDecimal total) {
}
