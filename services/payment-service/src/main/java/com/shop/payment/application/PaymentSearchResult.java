package com.shop.payment.application;

import com.shop.payment.domain.Payment;

import java.util.List;

/**
 * @param customers the names for these payments, if we know them
 * @param hasMore true: there are more than "total" payments, but nobody reads so many pages
 * @param similar true: nothing has exactly these words, so these are names that look alike
 * @param simple true: Elasticsearch is not ready, so we searched in MySQL, which does not know the names
 */
public record PaymentSearchResult(List<Payment> payments, List<Customer> customers, long total,
                                  boolean hasMore, boolean similar, boolean simple) {
}
