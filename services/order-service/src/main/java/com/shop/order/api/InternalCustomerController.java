package com.shop.order.api;

import com.shop.order.application.CustomerDataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** For identity-service only. A customer cannot delete the account while an order is not finished. */
@RestController
public class InternalCustomerController {

    public record UnfinishedOrders(long count) {
    }

    private final CustomerDataService customerDataService;

    public InternalCustomerController(CustomerDataService customerDataService) {
        this.customerDataService = customerDataService;
    }

    @GetMapping("/internal/customers/{id}/unfinished-orders")
    public UnfinishedOrders countUnfinished(@PathVariable String id) {
        return new UnfinishedOrders(customerDataService.countUnfinished(id));
    }
}
