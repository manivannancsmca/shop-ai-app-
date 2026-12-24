package com.shop.payment.api;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import com.shop.payment.domain.RefundStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * reference: our id for this payment at the payment company.
 * startedAt: when the customer opened the payment page, or null.
 * refunded: the money that is already back at the customer.
 */
public record AdminPaymentResponse(
        Long id,
        Long orderId,
        String customerId,
        String reference,
        BigDecimal amount,
        String currency,
        String status,
        Instant startedAt,
        BigDecimal refunded,
        List<RefundResponse> refunds) {

    public record RefundResponse(Long returnId, BigDecimal amount, String status, Instant createdAt) {
    }

    /** "allRefunds" can also have the refunds of other payments. */
    public static AdminPaymentResponse from(Payment payment, List<Refund> allRefunds) {
        // A cancelled order: the whole amount. Returned products: each one has its own refund
        BigDecimal refunded = payment.getStatus() == PaymentStatus.REFUNDED ? payment.getAmount() : BigDecimal.ZERO;
        List<Refund> refunds = allRefunds.stream()
                .filter(refund -> refund.getPayment().getId().equals(payment.getId()))
                .toList();
        for (Refund refund : refunds) {
            if (refund.getStatus() == RefundStatus.DONE) {
                refunded = refunded.add(refund.getAmount());
            }
        }
        return new AdminPaymentResponse(
                payment.getId(), payment.getOrderId(), payment.getCustomerId(), payment.getReference(),
                payment.getAmount(), payment.getCurrency(), payment.getStatus().name(), payment.getStartedAt(), refunded,
                refunds.stream()
                        .map(refund -> new RefundResponse(refund.getReturnId(), refund.getAmount(),
                                refund.getStatus().name(), refund.getCreatedAt()))
                        .toList());
    }
}
