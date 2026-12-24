package com.shop.payment.api;

import java.util.List;

public record PaymentPageResponse(List<AdminPaymentResponse> payments, int page, int size, long total) {
}
