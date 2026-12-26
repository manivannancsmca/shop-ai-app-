package com.shop.order.api;

import com.shop.order.application.CouponService;
import com.shop.order.domain.Coupon;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * Shows the customer in the cart what a coupon does. This is only a preview with the total of the browser.
 * The quote checks the coupon again, with the real prices.
 */
@RestController
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping("/api/coupons/{code}")
    public CouponPreview check(@AuthenticationPrincipal Jwt login, @PathVariable String code,
                               @RequestParam @DecimalMin("0") @DecimalMax("1000000000") BigDecimal total) {
        Coupon coupon = couponService.check(code, login.getSubject(), total);
        BigDecimal discount = coupon.calculateDiscount(total);
        return new CouponPreview(coupon.getCode(), coupon.getPercent(), coupon.getAmount(), discount,
                total.subtract(discount));
    }

    /** percent or amount is null. total: what the customer pays with the coupon. */
    public record CouponPreview(String code, Integer percent, BigDecimal amount, BigDecimal discount, BigDecimal total) {
    }
}
