package com.shop.order.application;

import com.shop.order.domain.Quote;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface QuoteRepository extends JpaRepository<Quote, String> {

    Optional<Quote> findByIdAndCustomerId(String id, String customerId);

    /** If the customer clicks twice, the second click waits here until the first one is saved. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quote q where q.id = :id and q.customerId = :customerId")
    Optional<Quote> findAndLock(String id, String customerId);

    /** The quotes stay, because an order knows its quote. */
    @Modifying
    @Query("""
            update Quote q set q.address.fullName = 'Deleted customer', q.address.mobile = '', q.address.street = '',
                               q.address.city = '', q.address.pinCode = ''
            where q.customerId = :customerId
            """)
    void removePersonalData(String customerId);
}
