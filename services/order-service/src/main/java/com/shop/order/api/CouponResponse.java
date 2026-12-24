package com.shop.order.api;

import com.shop.order.domain.Coupon;

import java.math.BigDecimal;
import java.time.LocalDate;

/** For the admin. uses: how many orders have this coupon. */
public record CouponResponse(Long id, String code, int percent, BigDecimal minimumTotal, long uses, int maxUses,
                             LocalDate lastDay, boolean active, Long version) {

    public static CouponResponse from(Coupon coupon, long uses) {
        return new CouponResponse(coupon.getId(), coupon.getCode(), coupon.getPercent(), coupon.getMinimumTotal(),
                uses, coupon.getMaxUses(), coupon.getLastDay(), coupon.isActive(), coupon.getVersion());
    }
}
