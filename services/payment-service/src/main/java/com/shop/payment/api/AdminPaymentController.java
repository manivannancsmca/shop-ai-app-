package com.shop.payment.api;

import com.shop.payment.application.AdminPaymentService;
import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * An admin can only read here. To send money back, cancel the order or receive the return:
 * then the order and the payment always fit together. SecurityConfig allows only the role ADMIN.
 */
@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentController {

    private final AdminPaymentService adminPaymentService;

    public AdminPaymentController(AdminPaymentService adminPaymentService) {
        this.adminPaymentService = adminPaymentService;
    }

    /**
     * All filters are optional. The newest order comes first.
     * @param q an order number, or the beginning of a payment reference
     */
    @GetMapping
    public PaymentPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                    @RequestParam(required = false) PaymentStatus status,
                                    @RequestParam(required = false) String customerId,
                                    @RequestParam(required = false) Long orderId,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<Payment> result = adminPaymentService.listPayments(q, status, customerId, orderId, page, size);
        List<Refund> refunds = adminPaymentService.listRefunds(result.getContent());
        List<AdminPaymentResponse> payments = result.getContent().stream()
                .map(payment -> AdminPaymentResponse.from(payment, refunds))
                .toList();
        return new PaymentPageResponse(payments, page, size, result.getTotalElements());
    }
}
