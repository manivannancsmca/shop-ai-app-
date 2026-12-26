package com.shop.notification.application;

import com.shop.notification.domain.Email;
import com.shop.notification.domain.EmailStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface EmailRepository extends JpaRepository<Email, Long> {

    List<Email> findTop20ByStatusAndNextTryAtBeforeOrderById(EmailStatus status, Instant time);

    @Modifying
    @Query("delete from Email e where e.customerId = :customerId")
    void deleteByCustomer(String customerId);
}
