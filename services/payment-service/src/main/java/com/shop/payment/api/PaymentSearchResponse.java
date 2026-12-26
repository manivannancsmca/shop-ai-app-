package com.shop.payment.api;

import com.shop.payment.application.Customer;

import java.util.List;

/** See PaymentSearchResult for the meaning of the last fields. */
public record PaymentSearchResponse(List<AdminPaymentResponse> payments, List<Customer> customers,
                                    int page, int size, long total, boolean hasMore, boolean similar, boolean simple) {
}
