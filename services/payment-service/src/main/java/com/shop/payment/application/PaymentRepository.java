package com.shop.payment.application;

import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** What the admin filters. The list and its sums use the same text, so they always fit together. */
    String FILTER = """
            (:status is null or p.status = :status)
              and (:customerId is null or p.customerId = :customerId)
              and (:orderId is null or p.orderId = :orderId)
              and (:referenceStart is null or p.reference like :referenceStart escape '!' or p.orderId = :number)
              and (:start is null or p.startedAt >= :start)
              and (:end is null or p.startedAt < :end)
              and (:minAmount is null or p.amount >= :minAmount)
              and (:maxAmount is null or p.amount <= :maxAmount)
            """;

    // Always search with the customer id, so a customer can never open another customer's payment
    Optional<Payment> findByOrderIdAndCustomerId(Long orderId, String customerId);

    List<Payment> findByStatus(PaymentStatus status);

    List<Payment> findByStatusInAndStartedAtBetween(List<PaymentStatus> statuses, Instant from, Instant to);

    /**
     * For admins. A filter that is null is not used.
     * @param referenceStart the beginning of the reference and "%"
     * @param number finds the order with this number too. Only used together with referenceStart, and can be null
     */
    @Query("select p from Payment p where " + FILTER)
    Page<Payment> search(PaymentStatus status, String customerId, Long orderId,
                         String referenceStart, Long number, Instant start, Instant end,
                         BigDecimal minAmount, BigDecimal maxAmount, Pageable pageable);

    /** The filters are the same as in search. The sum is 0 if there is no payment. */
    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status in :statuses and " + FILTER)
    BigDecimal sumAmounts(List<PaymentStatus> statuses, PaymentStatus status, String customerId, Long orderId,
                          String referenceStart, Long number, Instant start, Instant end,
                          BigDecimal minAmount, BigDecimal maxAmount);

    /** "from" is included, "end" is not. The oldest order comes first. */
    @Query("""
            select p from Payment p
            where p.status in :statuses and p.startedAt >= :from and p.startedAt < :end
            order by p.orderId
            """)
    List<Payment> findStartedBetween(List<PaymentStatus> statuses, Instant from, Instant end);

    // The two methods below lock the row, so two changes of one payment happen one after the other

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.reference = :reference")
    Optional<Payment> findAndLockByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.orderId = :orderId")
    Optional<Payment> findAndLockByOrderId(Long orderId);
}
