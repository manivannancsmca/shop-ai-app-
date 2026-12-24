package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.Refund;
import com.shop.payment.domain.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByStatus(RefundStatus status);

    List<Refund> findByPaymentId(Long paymentId);

    List<Refund> findByPaymentInOrderById(List<Payment> payments);
}
