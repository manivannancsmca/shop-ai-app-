package com.shop.notification.application;

import com.shop.events.OrderEvent;
import com.shop.events.PaymentEvent;
import com.shop.notification.domain.Email;
import com.shop.notification.domain.Notification;
import com.shop.notification.domain.ProcessedEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Turns events into messages for the customer. */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailRepository emailRepository;
    private final ProcessedEventRepository processedEventRepository;

    public NotificationService(NotificationRepository notificationRepository, EmailRepository emailRepository,
                               ProcessedEventRepository processedEventRepository) {
        this.notificationRepository = notificationRepository;
        this.emailRepository = emailRepository;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public void orderChanged(OrderEvent event) {
        String order = "KD-" + event.getOrderId(); // the order number the customer knows
        String title;
        String text;

        switch (event.getEventType()) {
            case "OrderPlaced" -> {
                title = "We received your order " + order;
                text = "Thank you for your order. The total is "
                        + money(event.getTotal(), event.getCurrency()) + ". Please pay within 15 minutes.";
            }
            case "OrderConfirmed" -> {
                title = "Your order " + order + " is confirmed";
                text = "We received your payment and are packing your order.";
            }
            case "OrderShipped" -> {
                title = "Your order " + order + " is on its way";
                text = "It was sent with " + event.getCourier()
                        + ". The tracking number is " + event.getTrackingNumber() + ".";
            }
            case "OrderDelivered" -> {
                title = "Your order " + order + " was delivered";
                text = "We hope you like it.";
            }
            case "OrderCancelled" -> {
                title = "Your order " + order + " was cancelled";
                text = event.getReason() + " If you already paid, we send your money back.";
            }
            default -> {
                return; // a new kind of event that we do not know yet
            }
        }
        saveMessage(event.getEventId(), event.getCustomerId(), title, text);
    }

    @Transactional
    public void refundCompleted(PaymentEvent event) {
        saveMessage(event.getEventId(), event.getCustomerId(),
                "We sent your money back for order KD-" + event.getOrderId(),
                "The amount is " + money(event.getAmount(), event.getCurrency()) + ".");
    }

    /**
     * Saves the message for the shop and the email together. We do not send the email here:
     * if the mail server is down, the message is safe in the database, and EmailJob tries again.
     */
    private void saveMessage(String eventId, String customerId, String title, String text) {
        if (processedEventRepository.existsById(eventId)) {
            return; // Kafka can deliver an event twice, but the customer gets only one email
        }
        processedEventRepository.save(new ProcessedEvent(eventId));
        notificationRepository.save(new Notification(customerId, title, text));
        emailRepository.save(new Email(customerId, title, text));
    }

    private String money(BigDecimal amount, String currency) {
        return currency + " " + amount.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public Page<Notification> list(String customerId, int page, int size) {
        return notificationRepository.findByCustomerId(customerId,
                PageRequest.of(page, size, Sort.by("id").descending()));
    }

    @Transactional(readOnly = true)
    public long countUnread(String customerId) {
        return notificationRepository.countByCustomerIdAndReadAtIsNull(customerId);
    }

    @Transactional
    public void markRead(String customerId, Long id) {
        notificationRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new NotFoundException("Notification " + id + " was not found."))
                .markRead();
    }
}
