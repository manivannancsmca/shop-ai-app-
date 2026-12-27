package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.Refund;
import com.shop.payment.domain.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByStatus(RefundStatus status);

    List<Refund> findByPaymentId(Long paymentId);

    List<Refund> findByPaymentInOrderById(List<Payment> payments);

    /** The money for returned products that is back at the customers. The filters are for the payment. */
    @Query("select coalesce(sum(r.amount), 0) from Refund r join r.payment p where r.status = :refundStatus and "
            + PaymentRepository.FILTER)
    BigDecimal sumAmounts(RefundStatus refundStatus, PaymentStatus status, String customerId, Long orderId,
                          String referenceStart, Long number, Instant start, Instant end,
                          BigDecimal minAmount, BigDecimal maxAmount);
}
