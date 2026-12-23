package com.shop.payment.api;

import com.shop.payment.application.PaymentService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// TODO login phase: take the customer id from the login token. A header can be faked by anyone.
@RestController
@RequestMapping("/api/payments/orders/{orderId}")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** 404 for the first seconds of a new order, until the stock is reserved. */
    @GetMapping
    public PaymentResponse get(@RequestHeader("X-Customer-Id") @NotBlank @Size(max = 50) String customerId,
                               @PathVariable Long orderId) {
        return PaymentResponse.from(paymentService.getPayment(customerId, orderId));
    }

    /** Gives the address of the payment page. The customer pays there, so we never see card data. */
    @PostMapping("/start")
    public StartPaymentResponse start(@RequestHeader("X-Customer-Id") @NotBlank @Size(max = 50) String customerId,
                                      @PathVariable Long orderId) {
        return new StartPaymentResponse(paymentService.startPayment(customerId, orderId));
    }
}
