package com.shop.payment.api;

import com.shop.payment.application.AdminPaymentService;
import com.shop.payment.application.ListOptions;
import com.shop.payment.application.PaymentSums;
import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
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
     * All filters are optional. Usually the newest order comes first. The days are the days when the payment page was opened.
     * @param q an order number, or the beginning of a payment reference
     */
    @GetMapping
    public PaymentPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                    @RequestParam(required = false) PaymentStatus status,
                                    @RequestParam(required = false) String customerId,
                                    @RequestParam(required = false) Long orderId,
                                    @Valid @ParameterObject ListOptions options,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<Payment> result = adminPaymentService.listPayments(q, status, customerId, orderId, options, page, size);
        return new PaymentPageResponse(addRefunds(result.getContent()), page, size, result.getTotalElements());
    }

    /** The sums of all pages. The filters are the same as in the list. */
    @GetMapping("/sums")
    public PaymentSums sum(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                           @RequestParam(required = false) PaymentStatus status,
                           @RequestParam(required = false) String customerId,
                           @RequestParam(required = false) Long orderId,
                           @Valid @ParameterObject ListOptions options) {
        return adminPaymentService.sumPayments(q, status, customerId, orderId, options);
    }

    /**
     * All paid orders of one month, without pages. The website makes a file for the bookkeeping with it.
     * @param month for example 2026-12
     */
    @GetMapping("/paid")
    public List<AdminPaymentResponse> listPaid(@RequestParam YearMonth month) {
        return addRefunds(adminPaymentService.listPaid(month));
    }

    private List<AdminPaymentResponse> addRefunds(List<Payment> payments) {
        List<Refund> refunds = adminPaymentService.listRefunds(payments);
        return payments.stream()
                .map(payment -> AdminPaymentResponse.from(payment, refunds))
                .toList();
    }
}
