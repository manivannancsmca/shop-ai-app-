package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.SagaEvent;
import com.shop.order.domain.WaitingFor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Shows an admin what happened in the saga of an order. In a choreography no service is the boss, so nobody
 * knows the whole story. But all events of the saga come from us or come to us, so we can collect them here.
 */
@Service
public class SagaHistoryService {

    private final OrderRepository orderRepository;
    private final SagaEventRepository sagaEventRepository;
    private final Duration stuckAfter;

    public SagaHistoryService(OrderRepository orderRepository, SagaEventRepository sagaEventRepository,
                              @Value("${order.stuck-after}") Duration stuckAfter) {
        this.orderRepository = orderRepository;
        this.sagaEventRepository = sagaEventRepository;
        this.stuckAfter = stuckAfter;
    }

    @Transactional(readOnly = true)
    public SagaState getSaga(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " was not found."));
        List<SagaEvent> events = sagaEventRepository.findByOrderIdOrderByOccurredAtAscSavedAtAsc(orderId);

        WaitingFor waitingFor = findWaitingFor(order, events);
        if (waitingFor == null) {
            return new SagaState(null, null, false, events);
        }
        Instant since = order.getHistory().getLast().changedAt();
        return new SagaState(waitingFor, since, since.isBefore(Instant.now().minus(stuckAfter)), events);
    }

    /** The orders that wait too long. The longest one comes first. */
    @Transactional(readOnly = true)
    public Page<Order> listStuck(int page, int size) {
        Page<Order> orders = orderRepository.findStuck(Instant.now().minus(stuckAfter),
                PageRequest.of(page, size, Sort.by("id")));
        for (Order order : orders) {
            // JPA loads lists only when we use them. Use them now, before the transaction ends
            order.getItems().size();
            order.getHistory().size();
        }
        return orders;
    }

    /** The same rules as in OrderRepository.findStuck. If you change one, change the other too. */
    private WaitingFor findWaitingFor(Order order, List<SagaEvent> events) {
        return switch (order.getStatus()) {
            case PLACED -> WaitingFor.STOCK;
            case STOCK_RESERVED -> WaitingFor.PAYMENT;
            case REFUND_PENDING -> WaitingFor.REFUND;
            case CANCELLED, REFUNDED -> has(events, "StockReserved") && !has(events, "StockReleased")
                    ? WaitingFor.STOCK_BACK : null;
            case CONFIRMED, SHIPPED, DELIVERED -> null; // a person does the next step, not a service
        };
    }

    private boolean has(List<SagaEvent> events, String eventType) {
        return events.stream().anyMatch(event -> event.getEventType().equals(eventType));
    }
}
