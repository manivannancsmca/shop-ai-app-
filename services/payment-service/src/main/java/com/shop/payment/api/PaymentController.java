package com.shop.payment.api;

import com.shop.payment.application.PaymentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/orders/{orderId}")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** 404 for the first seconds of a new order, until the stock is reserved. */
    @GetMapping
    public PaymentResponse get(@AuthenticationPrincipal Jwt login,
                               @PathVariable Long orderId) {
        return PaymentResponse.from(paymentService.getPayment(login.getSubject(), orderId));
    }

    /** Says where the customer pays: a page or a window of the provider. So we never see card data. */
    @PostMapping("/start")
    public StartPaymentResponse start(@AuthenticationPrincipal Jwt login,
                                      @PathVariable Long orderId) {
        return StartPaymentResponse.from(paymentService.startPayment(login.getSubject(), orderId));
    }

    /** The website calls this when the payment window closes, so the customer does not wait for PaymentJob. */
    @PostMapping("/check")
    public PaymentResponse check(@AuthenticationPrincipal Jwt login,
                                 @PathVariable Long orderId) {
        return PaymentResponse.from(paymentService.checkPayment(login.getSubject(), orderId));
    }
}
