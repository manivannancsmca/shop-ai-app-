package com.shop.notification.application;

import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Messages that a service could not handle. An admin sends them again or ignores them. */
@Service
public class FailedMessageService {

    private static final Logger log = LoggerFactory.getLogger(FailedMessageService.class);

    /** The same time as in Kafka. The texts in a message can be private, so we do not keep them longer. */
    private static final Duration KEEP = Duration.ofDays(30);

    private final FailedMessageRepository failedMessageRepository;
    private final MessageSender messageSender;

    public FailedMessageService(FailedMessageRepository failedMessageRepository, MessageSender messageSender) {
        this.failedMessageRepository = failedMessageRepository;
        this.messageSender = messageSender;
    }

    /** status is null for all. */
    @Transactional(readOnly = true)
    public Page<FailedMessage> list(String text, FailedMessageStatus status, ListOptions options, int page, int size) {
        Sort sort = options.toSort(Sort.by("id").descending(), "id", "eventType", "service", "failedAt", "status");
        return failedMessageRepository.findAll(
                AdminFilter.failedMessages(text, status).and(options.onTheseDays("failedAt")), PageRequest.of(page, size, sort));
    }

    /** The order is important: the services must get "placed" before "cancelled". */
    @Transactional(readOnly = true)
    public Page<FailedMessage> listOldestFirst(String text, FailedMessageStatus status, int size) {
        return failedMessageRepository.findAll(AdminFilter.failedMessages(text, status),
                PageRequest.of(0, size, Sort.by("id")));
    }

    /**
     * Sends the message to its old topic, so every service of this topic gets it once more.
     * This is safe: a service that already handled the event knows its id or its version, and skips it.
     */
    @Transactional
    public FailedMessage retry(Long id, String adminId) {
        FailedMessage message = find(id);
        message.markRetried();
        failedMessageRepository.saveAndFlush(message); // if two admins click together, the second one stops here
        messageSender.send(message.getTopic(), message.getMessageKey(), message.getPayload());
        log.info("Admin {} sent the failed message {} again", adminId, id);
        return message;
    }

    @Transactional
    public FailedMessage ignore(Long id, String adminId) {
        FailedMessage message = find(id);
        message.ignore();
        log.info("Admin {} ignored the failed message {}", adminId, id);
        return message;
    }

    @Transactional
    public void deleteOld() {
        failedMessageRepository.deleteByFailedAtBefore(Instant.now().minus(KEEP));
    }

    private FailedMessage find(Long id) {
        return failedMessageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Message " + id + " was not found."));
    }
}
