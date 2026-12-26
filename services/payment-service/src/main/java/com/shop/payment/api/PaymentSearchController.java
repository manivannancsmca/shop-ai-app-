package com.shop.payment.api;

import com.shop.payment.application.AdminPaymentService;
import com.shop.payment.application.PaymentFilter;
import com.shop.payment.application.PaymentSearchResult;
import com.shop.payment.application.PaymentSearchService;
import com.shop.payment.application.PaymentSums;
import com.shop.payment.application.SearchQueue;
import com.shop.payment.domain.Refund;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The search on the page "Payments". SecurityConfig allows only the role ADMIN.
 * POST and not GET: the text can be a name or an email, and it must not be in the address of a call. Addresses are in the logs.
 */
@RestController
@RequestMapping("/api/admin/payments/search")
public class PaymentSearchController {

    private final PaymentSearchService paymentSearchService;
    private final AdminPaymentService adminPaymentService;
    private final SearchQueue searchQueue;

    public PaymentSearchController(PaymentSearchService paymentSearchService, AdminPaymentService adminPaymentService,
                                   SearchQueue searchQueue) {
        this.paymentSearchService = paymentSearchService;
        this.adminPaymentService = adminPaymentService;
        this.searchQueue = searchQueue;
    }

    @PostMapping
    public PaymentSearchResponse search(@Valid @RequestBody SearchPaymentsRequest request) {
        PaymentSearchResult result = paymentSearchService.search(
                new PaymentFilter(request.text().strip(), request.status(), request.customerId()),
                request.page(), request.size());
        List<Refund> refunds = adminPaymentService.listRefunds(result.payments());
        return new PaymentSearchResponse(
                result.payments().stream().map(payment -> AdminPaymentResponse.from(payment, refunds)).toList(),
                result.customers(), request.page(), request.size(), result.total(),
                result.hasMore(), result.similar(), result.simple());
    }

    /** The sums of all pages. */
    @PostMapping("/sums")
    public PaymentSums sum(@Valid @RequestBody SumPaymentsRequest request) {
        return paymentSearchService.sum(
                new PaymentFilter(request.text().strip(), request.status(), request.customerId()));
    }

    /** Copies all payments to the search again, if something there is wrong. It runs in the background. */
    @PostMapping("/rebuild")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void rebuild() {
        searchQueue.addAll();
    }
}
