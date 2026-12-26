package com.shop.order.api;

import com.shop.order.domain.Coupon;

import java.math.BigDecimal;
import java.time.LocalDate;

/** For the admin. percent or amount is null. uses: how many orders have this coupon. */
public record CouponResponse(Long id, String code, Integer percent, BigDecimal amount, BigDecimal minimumTotal, long uses,
                             int maxUses, LocalDate firstDay, LocalDate lastDay, boolean active, Long version) {

    public static CouponResponse from(Coupon coupon, long uses) {
        return new CouponResponse(coupon.getId(), coupon.getCode(), coupon.getPercent(), coupon.getAmount(),
                coupon.getMinimumTotal(), uses, coupon.getMaxUses(), coupon.getFirstDay(), coupon.getLastDay(), coupon.isActive(), coupon.getVersion());
    }
}
