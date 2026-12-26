package com.shop.payment.application;

import com.shop.events.InventoryEvent;
import com.shop.events.OrderEvent;
import com.shop.payment.domain.BusinessRuleException;
import com.shop.payment.domain.Payment;
import com.shop.payment.domain.PaymentStatus;
import com.shop.payment.domain.ProcessedEvent;
import com.shop.payment.domain.Refund;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Every change of a payment in our database. Each method is one short transaction.
 * This class never calls the provider: PaymentService does that.
 */
@Service
public class PaymentUpdateService {

    private static final Logger log = LoggerFactory.getLogger(PaymentUpdateService.class);

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final PaymentEventService paymentEventService;

    public PaymentUpdateService(PaymentRepository paymentRepository,
                                RefundRepository refundRepository,
                                ProcessedEventRepository processedEventRepository,
                                PaymentEventService paymentEventService) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.processedEventRepository = processedEventRepository;
        this.paymentEventService = paymentEventService;
    }

    /** StockReserved: now the customer can pay. */
    @Transactional
    public void stockReserved(InventoryEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        if (paymentRepository.findAndLockByOrderId(event.getOrderId()).isPresent()) {
            return; // OrderCancelled arrived first, see below
        }
        paymentRepository.save(new Payment(
                event.getOrderId(), event.getCustomerId(), event.getTotal(), event.getCurrency()));
        log.info("Order {}: waiting for payment", event.getOrderId());
    }

    /** OrderCancelled: stop the payment, or send the money back if it was already paid. */
    @Transactional
    public void orderCancelled(OrderEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        Optional<Payment> found = paymentRepository.findAndLockByOrderId(event.getOrderId());
        if (found.isEmpty()) {
            // This event comes from another topic than StockReserved, so it can arrive first.
            // Save a cancelled payment, so nobody can pay for this order later.
            Payment payment = new Payment(
                    event.getOrderId(), event.getCustomerId(), event.getTotal(), event.getCurrency());
            payment.cancel();
            paymentRepository.save(payment);
            return;
        }
        Payment payment = found.get();
        if (payment.canBePaid()) {
            payment.cancel();
        } else if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            payment.requestRefund();
            log.info("Order {}: cancelled after payment, refund requested", event.getOrderId());
        }
    }

    /** ReturnReceived: send the money for one returned product back. PaymentJob does it a moment later. */
    @Transactional
    public void returnReceived(OrderEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        // The payment row is locked, so two refunds of one order are checked one after the other
        Payment payment = findByOrderId(event.getOrderId());
        BigDecimal sum = event.getTotal();
        for (Refund refund : refundRepository.findByPaymentId(payment.getId())) {
            sum = sum.add(refund.getAmount());
        }
        if (payment.getStatus() != PaymentStatus.SUCCEEDED || sum.compareTo(payment.getAmount()) > 0) {
            // This must never happen. The event goes to the dead-letter topic, and no money is sent
            throw new BusinessRuleException("REFUND_NOT_POSSIBLE",
                    "Return " + event.getReturnId() + ": we cannot refund more than the customer paid.");
        }
        refundRepository.save(new Refund(payment, event.getReturnId(), event.getTotal()));
        log.info("Order {}: refund for return {} requested", event.getOrderId(), event.getReturnId());
    }

    @Transactional
    public void markReturnRefunded(Long refundId) {
        Refund refund = refundRepository.findById(refundId).orElseThrow();
        refund.markDone();
        paymentEventService.saveReturnRefunded(refund);
        log.info("Order {}: return {} refunded", refund.getPayment().getOrderId(), refund.getReturnId());
    }

    @Transactional
    public void markStarted(Long orderId) {
        findByOrderId(orderId).start();
    }

    @Transactional
    public void markUnknown(Long orderId) {
        findByOrderId(orderId).markUnknown();
    }

    @Transactional
    public void webhookReceived(WebhookMessage message) {
        if (alreadyHandled(message.eventId())) {
            return;
        }
        saveResult(message.reference(), message.status());
    }

    /**
     * The provider told us the result. The webhook and PaymentJob both use this method,
     * so the same result can arrive more than once. Only the first one changes something.
     */
    @Transactional
    public void saveResult(String reference, ProviderStatus result) {
        Payment payment = paymentRepository.findAndLockByReference(reference)
                .orElseThrow(() -> new NotFoundException("Payment " + reference + " was not found."));

        if (result == ProviderStatus.SUCCEEDED) {
            if (payment.canBePaid()) {
                payment.succeed();
                paymentEventService.saveEvent("PaymentCompleted", payment);
                log.info("Order {}: paid", payment.getOrderId());
            } else if (payment.getStatus() == PaymentStatus.CANCELLED || payment.getStatus() == PaymentStatus.FAILED) {
                payment.requestRefund();
                // notification-service tells the admins
                paymentEventService.saveEvent("PaidTooLate", payment);
                log.warn("Order {}: paid after it was cancelled, refund requested", payment.getOrderId());
            }
        } else if (result == ProviderStatus.FAILED && payment.canBePaid()) {
            payment.fail();
            paymentEventService.saveEvent("PaymentFailed", payment);
            log.info("Order {}: payment failed", payment.getOrderId());
        }
    }

    @Transactional
    public void markRefunded(String reference) {
        Payment payment = paymentRepository.findAndLockByReference(reference).orElseThrow();
        payment.markRefunded();
        paymentEventService.saveEvent("RefundCompleted", payment);
        log.info("Order {}: refunded", payment.getOrderId());
    }

    private Payment findByOrderId(Long orderId) {
        return paymentRepository.findAndLockByOrderId(orderId)
                .orElseThrow(() -> new NotFoundException("There is no payment for order " + orderId + "."));
    }

    private boolean alreadyHandled(String eventId) {
        if (processedEventRepository.existsById(eventId)) {
            log.info("Skipped event {}, because it was already handled", eventId);
            return true;
        }
        processedEventRepository.save(new ProcessedEvent(eventId));
        return false;
    }
}
