package com.shop.order.infrastructure;

import com.shop.order.application.OrderRepository;
import com.shop.order.application.OrderSagaService;
import com.shop.order.domain.OrderStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Cancels orders that were not paid in time, so the items can be sold to somebody else. */
@Component
public class OrderTimeoutJob {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutJob.class);

    private final OrderRepository orderRepository;
    private final OrderSagaService orderSagaService;
    private final Duration paymentTimeout;

    public OrderTimeoutJob(OrderRepository orderRepository, OrderSagaService orderSagaService,
                           @Value("${order.payment-timeout}") Duration paymentTimeout) {
        this.orderRepository = orderRepository;
        this.orderSagaService = orderSagaService;
        this.paymentTimeout = paymentTimeout;
    }

    @Scheduled(fixedDelayString = "30s")
    public void cancelUnpaidOrders() {
        List<OrderStatus> notPaid = List.of(OrderStatus.PLACED, OrderStatus.STOCK_RESERVED);
        Instant tooOld = Instant.now().minus(paymentTimeout);

        for (Long orderId : orderRepository.findIdsPlacedBefore(notPaid, tooOld)) {
            try {
                orderSagaService.cancelUnpaidOrder(orderId);
            } catch (RuntimeException exception) {
                // One problem must not stop the other orders. We try this one again in 30 seconds.
                log.warn("Could not cancel order {}", orderId, exception);
            }
        }
    }
}
