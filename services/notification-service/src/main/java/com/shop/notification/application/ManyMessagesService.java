package com.shop.notification.application;

import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.FailedMessageStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

/**
 * Sends many failed messages again, or ignores them, with one click.
 * It is not a method of FailedMessageService: a call inside the same class does not start a new transaction.
 */
@Service
public class ManyMessagesService {

    private static final Logger log = LoggerFactory.getLogger(ManyMessagesService.class);

    /** Not more with one click, so the admin does not wait long for the answer. */
    static final int LIMIT = 100;

    private final FailedMessageService failedMessageService;

    public ManyMessagesService(FailedMessageService failedMessageService) {
        this.failedMessageService = failedMessageService;
    }

    /**
     * Sends the open messages that the search finds. Every message has its own transaction.
     * If Kafka stops in the middle, the messages before that stay "sent again", and the others stay open.
     */
    public ManyMessagesResult retryAll(String text, String adminId) {
        Page<FailedMessage> messages = failedMessageService.listOldestFirst(text, FailedMessageStatus.OPEN, LIMIT);
        int done = 0;
        for (FailedMessage message : messages) {
            try {
                failedMessageService.retry(message.getId(), adminId);
                done++;
            } catch (BusinessRuleException | OptimisticLockingFailureException exception) {
                // Another admin was faster with this one, so there is nothing to do
                log.info("Somebody already took care of the failed message {}", message.getId());
            }
        }
        return new ManyMessagesResult(done, messages.getTotalElements() - messages.getNumberOfElements());
    }

    /**
     * Ignores the open messages that the search finds. Nobody can undo this, so we are more careful than above:
     * a message that came after the admin looked at the list must not disappear unread.
     *
     * @param expected how many messages the admin saw
     */
    public ManyMessagesResult ignoreAll(String text, long expected, String adminId) {
        Page<FailedMessage> messages = failedMessageService.listOldestFirst(text, FailedMessageStatus.OPEN, LIMIT);
        if (messages.getTotalElements() != expected) {
            throw new BusinessRuleException("LIST_CHANGED",
                    "The list has just changed, so we ignored nothing. Please look at it again.");
        }
        int done = 0;
        for (FailedMessage message : messages) {
            try {
                failedMessageService.ignore(message.getId(), adminId);
                done++;
            } catch (BusinessRuleException | OptimisticLockingFailureException exception) {
                log.info("Somebody already took care of the failed message {}", message.getId());
            }
        }
        return new ManyMessagesResult(done, messages.getTotalElements() - messages.getNumberOfElements());
    }
}
