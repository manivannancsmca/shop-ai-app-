package com.shop.order.api;

import com.shop.order.application.SagaHistoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** For notification-service only. It sends an email to the admins if orders are stuck. */
@RestController
public class InternalOrderController {

    public record StuckOrders(long count) {
    }

    private final SagaHistoryService sagaHistoryService;

    public InternalOrderController(SagaHistoryService sagaHistoryService) {
        this.sagaHistoryService = sagaHistoryService;
    }

    @GetMapping("/internal/orders/stuck")
    public StuckOrders countStuck() {
        // We need only the number of all stuck orders, so one order on the page is enough
        return new StuckOrders(sagaHistoryService.listStuck(0, 1).getTotalElements());
    }
}
