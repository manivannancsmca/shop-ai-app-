package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /** For admins. A filter that is null is not used. */
    @Query("""
            select p from Payment p
            where (:status is null or p.status = :status)
              and (:customerId is null or p.customerId = :customerId)
              and (:orderId is null or p.orderId = :orderId)
            """)
    Page<Payment> search(PaymentStatus status, String customerId, Long orderId, Pageable pageable);

    // The two methods below lock the row, so two changes of one payment happen one after the other

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.reference = :reference")
    Optional<Payment> findAndLockByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.orderId = :orderId")
    Optional<Payment> findAndLockByOrderId(Long orderId);
}
