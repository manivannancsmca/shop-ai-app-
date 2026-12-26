package com.shop.notification.application;

import com.shop.notification.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Always search with the customer id, so a customer can never read another customer's message
    Optional<Notification> findByIdAndCustomerId(Long id, String customerId);

    Page<Notification> findByCustomerId(String customerId, Pageable pageable);

    long countByCustomerIdAndReadAtIsNull(String customerId);

    @Modifying
    @Query("delete from Notification e where e.customerId = :customerId")
    void deleteByCustomer(String customerId);
}
