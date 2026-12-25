package com.shop.gateway;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** For notification-service only. It sends an email to the admins if many checkouts fail. */
@RestController
public class InternalCheckoutController {

    private final CheckoutCounter checkoutCounter;

    public InternalCheckoutController(CheckoutCounter checkoutCounter) {
        this.checkoutCounter = checkoutCounter;
    }

    @GetMapping("/internal/checkouts")
    public CheckoutCounter.Checkouts count() {
        return checkoutCounter.count();
    }
}
