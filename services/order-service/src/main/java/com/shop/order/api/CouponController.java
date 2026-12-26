package com.shop.order.api;

import com.shop.order.application.CouponPreview;
import com.shop.order.application.QuoteService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Shows the customer in the cart what a coupon does. */
@RestController
public class CouponController {

    private final QuoteService quoteService;

    public CouponController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    /** POST, because the products of the cart are in the body. It saves nothing. */
    @PostMapping("/api/coupons/{code}/preview")
    public CouponPreview preview(@AuthenticationPrincipal Jwt login, @PathVariable String code,
                                 @Valid @RequestBody PreviewCouponRequest request) {
        return quoteService.previewCoupon(login.getSubject(), request.items(), code);
    }
}
