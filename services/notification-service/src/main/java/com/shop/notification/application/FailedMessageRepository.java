package com.shop.notification.application;

import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;

public interface FailedMessageRepository extends JpaRepository<FailedMessage, Long>, JpaSpecificationExecutor<FailedMessage> {

    boolean existsByDeadLetterTopicAndPartitionNumberAndMessageOffset(String topic, int partition, long offset);

    long countByStatus(FailedMessageStatus status);

    void deleteByFailedAtBefore(Instant time);
}
