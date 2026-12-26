package com.shop.order.application;

import com.shop.events.InventoryEvent;
import com.shop.events.PaymentEvent;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.ProcessedEvent;
import com.shop.order.domain.SagaEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The order part of the saga: changes an order because of something that
 * happened in another service, or because nothing happened for too long.
 */
@Service
public class OrderSagaService {

    private static final Logger log = LoggerFactory.getLogger(OrderSagaService.class);

    private final OrderRepository orderRepository;
    private final OrderReturnRepository returnRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final SagaEventRepository sagaEventRepository;
    private final OrderEventService orderEventService;

    public OrderSagaService(OrderRepository orderRepository, OrderReturnRepository returnRepository,
                            ProcessedEventRepository processedEventRepository,
                            SagaEventRepository sagaEventRepository, OrderEventService orderEventService) {
        this.orderRepository = orderRepository;
        this.returnRepository = returnRepository;
        this.processedEventRepository = processedEventRepository;
        this.sagaEventRepository = sagaEventRepository;
        this.orderEventService = orderEventService;
    }

    @Transactional
    public void paymentCompleted(PaymentEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        Order order = findOrder(event.getOrderId());
        if (!order.isWaitingForPayment()) {
            // The order was cancelled while the customer was paying. payment-service also
            // receives OrderCancelled, and will send the money back.
            log.warn("Order {} is {}, but a payment arrived", order.getId(), order.getStatus());
            saveInHistory(event, "The order was already cancelled, so the money must go back.");
            return;
        }
        if (order.getStatus() == OrderStatus.PLACED) {
            // The events come from two topics, so PaymentCompleted can overtake StockReserved.
            // A payment starts only after the stock is reserved, so this step is certain.
            order.markStockReserved();
        }
        saveInHistory(event, null);
        order.confirm();
        orderEventService.saveEvent("OrderConfirmed", order, null);
        log.info("Order {}: confirmed", order.getId());
    }

    @Transactional
    public void paymentFailed(PaymentEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        saveInHistory(event, null);
        cancelIfNotPaid(findOrder(event.getOrderId()), "The payment was not successful.");
    }

    /** The order stays cancelled, and payment-service sends the money back. We only remember it for the admin. */
    @Transactional
    public void paidTooLate(PaymentEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        saveInHistory(event, "The order was already cancelled, so the money must go back.");
    }

    @Transactional
    public void refundCompleted(PaymentEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        saveInHistory(event, null);
        if (event.getReturnId() != null) {
            // Only one returned product was paid back, so the order itself does not change
            returnRepository.findById(event.getReturnId())
                    .orElseThrow(() -> new NotFoundException("Return " + event.getReturnId() + " was not found."))
                    .markRefunded();
            log.info("Order {}: return {} refunded", event.getOrderId(), event.getReturnId());
            return;
        }
        findOrder(event.getOrderId()).markRefunded();
        log.info("Order {}: refunded", event.getOrderId());
    }

    @Transactional
    public void stockReserved(InventoryEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        Order order = findOrder(event.getOrderId());
        if (order.getStatus() != OrderStatus.PLACED) {
            // The customer cancelled before this event arrived. inventory-service will also
            // receive OrderCancelled, and will put the items back.
            log.info("Order {} is {}, so StockReserved changes nothing", order.getId(), order.getStatus());
            saveInHistory(event, "This changed nothing, because the order was already further.");
            return;
        }
        saveInHistory(event, null);
        order.markStockReserved();
        log.info("Order {}: stock reserved", order.getId());
    }

    @Transactional
    public void stockRejected(InventoryEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        saveInHistory(event, event.getReason());
        cancelIfNotPaid(findOrder(event.getOrderId()), event.getReason());
    }

    /** The order was cancelled before, so it does not change. We only remember that the items are back. */
    @Transactional
    public void stockReleased(InventoryEvent event) {
        if (alreadyHandled(event.getEventId())) {
            return;
        }
        saveInHistory(event, null);
    }

    /** Called by OrderTimeoutJob. Cancelling the order also gives the stock back. */
    @Transactional
    public void cancelUnpaidOrder(Long orderId) {
        cancelIfNotPaid(findOrder(orderId), "We did not receive a payment in time.");
    }

    private void cancelIfNotPaid(Order order, String reason) {
        if (order.isWaitingForPayment()) {
            order.cancel(reason);
            orderEventService.saveEvent("OrderCancelled", order, reason);
            log.info("Order {}: cancelled. {}", order.getId(), reason);
        }
    }

    private void saveInHistory(InventoryEvent event, String note) {
        sagaEventRepository.save(new SagaEvent(event.getEventId(), event.getOrderId(), "inventory-service",
                event.getEventType(), note, null, event.getOccurredAt()));
    }

    private void saveInHistory(PaymentEvent event, String note) {
        sagaEventRepository.save(new SagaEvent(event.getEventId(), event.getOrderId(), "payment-service",
                event.getEventType(), note, event.getReturnId(), event.getOccurredAt()));
    }

    private boolean alreadyHandled(String eventId) {
        if (processedEventRepository.existsById(eventId)) {
            log.info("Skipped event {}, because it was already handled", eventId);
            return true;
        }
        processedEventRepository.save(new ProcessedEvent(eventId));
        return false;
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " was not found."));
    }
}
