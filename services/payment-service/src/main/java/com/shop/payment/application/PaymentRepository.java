package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Always search with the customer id, so a customer can never open another customer's payment
    Optional<Payment> findByOrderIdAndCustomerId(Long orderId, String customerId);

    List<Payment> findByStatus(PaymentStatus status);

    List<Payment> findByStatusInAndStartedAtBetween(List<PaymentStatus> statuses, Instant from, Instant to);

    // The two methods below lock the row, so two changes of one payment happen one after the other

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.reference = :reference")
    Optional<Payment> findAndLockByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.orderId = :orderId")
    Optional<Payment> findAndLockByOrderId(Long orderId);
}
