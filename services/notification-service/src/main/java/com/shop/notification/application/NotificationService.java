package com.shop.notification.application;

import com.shop.events.CustomerEvent;
import com.shop.events.OrderEvent;
import com.shop.events.PaymentEvent;
import com.shop.events.WishlistEvent;
import com.shop.notification.domain.Email;
import com.shop.notification.domain.Notification;
import com.shop.notification.domain.ProcessedEvent;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher publisher;

    public NotificationService(NotificationRepository notificationRepository, EmailRepository emailRepository,
                               ProcessedEventRepository processedEventRepository, ApplicationEventPublisher publisher) {
        this.notificationRepository = notificationRepository;
        this.emailRepository = emailRepository;
        this.processedEventRepository = processedEventRepository;
        this.publisher = publisher;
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
                        + money(event.getTotal(), event.getCurrency()) + ". Please pay within 15 minutes." + deliveryText(event);
            }
            case "OrderConfirmed" -> {
                title = "Your order " + order + " is confirmed";
                text = "We received your payment and are packing your order." + deliveryText(event);
            }
            case "OrderPacked" -> {
                title = "Your order " + order + " is packed";
                text = "We send it soon. Then you get the tracking number." + deliveryText(event);
            }
            case "OrderShipped" -> {
                title = "Your order " + order + " is on its way";
                text = "It was sent with " + event.getCourier()
                        + ". The tracking number is " + event.getTrackingNumber() + "." + deliveryText(event);
            }
            case "OrderDelivered" -> {
                title = "Your order " + order + " was delivered";
                text = "We hope you like it.";
            }
            case "OrderCancelled" -> {
                title = "Your order " + order + " was cancelled";
                text = event.getReason() + " If you already paid, we send your money back.";
            }
            case "ReturnRequested" -> {
                title = "We received your return request for order " + order;
                text = "Please keep the product until we answer. We send you another email.";
            }
            case "ReturnAccepted" -> {
                title = "You can send the product from order " + order + " back";
                text = "Write the return number R-" + event.getReturnId() + " on the box and give it to the courier. "
                        + "You do not pay for the parcel. If you have a tracking number, write it on the page of your "
                        + "order. When the product is here, we send you "
                        + money(event.getTotal(), event.getCurrency()) + " back.";
            }
            case "ReturnRefused" -> {
                title = "We cannot take back the product from order " + order;
                text = "The reason is: " + event.getReason();
            }
            case "ReturnCancelled" -> {
                title = "You cancelled the return for order " + order;
                text = "Please keep the product and do not send it. We send no money back.";
            }
            default -> {
                return; // not interesting for the customer, or a new kind of event that we do not know yet
            }
        }
        saveMessage(event.getEventId(), event.getCustomerId(), event.getOrderId(), title, text);
    }

    /** Empty for the normal delivery with a courier. */
    private String deliveryText(OrderEvent event) {
        return event.getDeliveryTime() == null ? "" : " Your delivery time is " + event.getDeliveryTime() + ".";
    }

    @Transactional
    public void refundCompleted(PaymentEvent event) {
        saveMessage(event.getEventId(), event.getCustomerId(), event.getOrderId(),
                "We sent your money back for order KD-" + event.getOrderId(),
                "The amount is " + money(event.getAmount(), event.getCurrency()) + ".");
    }

    /** The customer notices it if somebody else changed the password. */
    @Transactional
    public void passwordChanged(CustomerEvent event) {
        saveMessage(event.getEventId(), event.getCustomerId(), null, "Your password was changed",
                "Did you not do this? Then choose a new password with \"Forgot password\" on the sign-in page.");
    }

    /** EmailJob asks for the address when it sends. This is still the old one, because the link was not used yet. */
    @Transactional
    public void emailChangeRequested(CustomerEvent event) {
        saveMessage(event.getEventId(), event.getCustomerId(), null, "Somebody wants to change your email address",
                "We sent a link to the new address. Did you not do this? Then change your password now, and the link stops working.");
    }

    @Transactional
    public void priceDropped(WishlistEvent event) {
        saveMessage(event.getEventId(), event.getCustomerId(), null, event.getProductName() + " is cheaper now",
                "It costs " + money(event.getNewPrice(), event.getCurrency()) + " instead of "
                        + money(event.getOldPrice(), event.getCurrency()) + ". You get this message because the product is on "
                        + "your wishlist. If you do not want it, remove the product from the wishlist.");
    }

    /**
     * Saves the message for the shop and the email together. We do not send the email here:
     * if the mail server is down, the message is safe in the database, and EmailJob tries again.
     */
    private void saveMessage(String eventId, String customerId, Long orderId, String title, String text) {
        if (processedEventRepository.existsById(eventId)) {
            return; // Kafka can deliver an event twice, but the customer gets only one email
        }
        processedEventRepository.save(new ProcessedEvent(eventId));
        notificationRepository.save(new Notification(customerId, title, text));
        emailRepository.save(new Email(customerId, title, text));
        publisher.publishEvent(new MessageSaved(customerId, orderId, title, text));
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
