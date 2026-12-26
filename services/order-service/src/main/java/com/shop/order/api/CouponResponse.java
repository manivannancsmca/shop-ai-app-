package com.shop.order.api;

import com.shop.order.domain.Coupon;

import java.math.BigDecimal;
import java.time.LocalDate;

/** For the admin. customerId is null if the coupon is for all customers, and category if it is for all products. percent or amount is null. uses: how many orders have this coupon. */
public record CouponResponse(Long id, String code, String customerId, String category, Integer percent, BigDecimal amount,
                             BigDecimal minimumTotal, long uses, int maxUses, LocalDate firstDay, LocalDate lastDay,
                             boolean active, Long version) {

    public static CouponResponse from(Coupon coupon, long uses) {
        return new CouponResponse(coupon.getId(), coupon.getCode(), coupon.getCustomerId(), coupon.getCategory(),
                coupon.getPercent(), coupon.getAmount(), coupon.getMinimumTotal(), uses, coupon.getMaxUses(), coupon.getFirstDay(),
                coupon.getLastDay(), coupon.isActive(), coupon.getVersion());
    }
}
