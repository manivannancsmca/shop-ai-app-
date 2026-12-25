package com.shop.notification.application;

import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface FailedMessageRepository extends JpaRepository<FailedMessage, Long> {

    boolean existsByDeadLetterTopicAndPartitionNumberAndMessageOffset(String topic, int partition, long offset);

    Page<FailedMessage> findByStatus(FailedMessageStatus status, Pageable pageable);

    long countByStatus(FailedMessageStatus status);

    void deleteByFailedAtBefore(Instant time);
}
