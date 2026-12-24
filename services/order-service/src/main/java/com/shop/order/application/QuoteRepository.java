package com.shop.order.application;

import com.shop.order.domain.Quote;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface QuoteRepository extends JpaRepository<Quote, String> {

    Optional<Quote> findByIdAndCustomerId(String id, String customerId);

    /** If the customer clicks twice, the second click waits here until the first one is saved. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quote q where q.id = :id and q.customerId = :customerId")
    Optional<Quote> findAndLock(String id, String customerId);
}
