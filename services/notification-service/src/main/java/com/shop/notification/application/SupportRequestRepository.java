package com.shop.notification.application;

import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, Long>, JpaSpecificationExecutor<SupportRequest> {

    Page<SupportRequest> findByCustomerId(String customerId, Pageable pageable);

    long countByCustomerIdAndStatus(String customerId, SupportStatus status);

    long countByStatus(SupportStatus status);

    Optional<SupportRequest> findFirstByStatusOrderByCreatedAt(SupportStatus status);

    long countByStatusAndCreatedAtBefore(SupportStatus status, Instant time);

    /** Open questions have no answeredAt, so they always stay. */
    @Modifying
    @Query("delete from SupportRequest e where e.answeredAt < :time")
    int deleteAnsweredBefore(Instant time);

    @Modifying
    @Query("delete from SupportRequest e where e.customerId = :customerId")
    void deleteByCustomer(String customerId);
}
