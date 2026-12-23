package com.shop.order.application;

import com.shop.events.InventoryEvent;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.ProcessedEvent;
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
    private final ProcessedEventRepository processedEventRepository;
    private final OrderEventService orderEventService;

    public OrderSagaService(OrderRepository orderRepository, ProcessedEventRepository processedEventRepository,
                            OrderEventService orderEventService) {
        this.orderRepository = orderRepository;
        this.processedEventRepository = processedEventRepository;
        this.orderEventService = orderEventService;
    }

    @Transactional
    public void stockReserved(InventoryEvent event) {
        if (alreadyHandled(event)) {
            return;
        }
        Order order = findOrder(event.getOrderId());
        if (order.getStatus() != OrderStatus.PLACED) {
            // The customer cancelled before this event arrived. inventory-service will also
            // receive OrderCancelled, and will put the items back.
            log.info("Order {} is {}, so StockReserved changes nothing", order.getId(), order.getStatus());
            return;
        }
        order.markStockReserved();
        log.info("Order {}: stock reserved", order.getId());
    }

    @Transactional
    public void stockRejected(InventoryEvent event) {
        if (alreadyHandled(event)) {
            return;
        }
        cancelIfPossible(findOrder(event.getOrderId()), event.getReason());
    }

    /** Called by OrderTimeoutJob. Cancelling the order also gives the stock back. */
    @Transactional
    public void cancelUnpaidOrder(Long orderId) {
        cancelIfPossible(findOrder(orderId), "We did not receive a payment in time.");
    }

    private void cancelIfPossible(Order order, String reason) {
        if (order.canBeCancelled()) {
            order.cancel(reason);
            orderEventService.saveEvent("OrderCancelled", order, reason);
            log.info("Order {}: cancelled. {}", order.getId(), reason);
        }
    }

    private boolean alreadyHandled(InventoryEvent event) {
        if (processedEventRepository.existsById(event.getEventId())) {
            log.info("Skipped {} for order {}, because it was already handled",
                    event.getEventType(), event.getOrderId());
            return true;
        }
        processedEventRepository.save(new ProcessedEvent(event.getEventId()));
        return false;
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " was not found."));
    }
}
