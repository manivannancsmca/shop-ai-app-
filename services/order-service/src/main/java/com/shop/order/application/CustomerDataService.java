package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.OrderStatus;
import com.shop.order.domain.ReturnStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** What happens to the orders when a customer deletes the account. */
@Service
public class CustomerDataService {

    private static final Logger log = LoggerFactory.getLogger(CustomerDataService.class);
    private static final List<OrderStatus> FINISHED_ORDERS =
            List.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.REFUNDED);
    private static final List<ReturnStatus> FINISHED_RETURNS = List.of(ReturnStatus.REFUNDED, ReturnStatus.REFUSED);

    private final OrderRepository orderRepository;
    private final OrderReturnRepository returnRepository;
    private final QuoteRepository quoteRepository;

    public CustomerDataService(OrderRepository orderRepository, OrderReturnRepository returnRepository,
                               QuoteRepository quoteRepository) {
        this.orderRepository = orderRepository;
        this.returnRepository = returnRepository;
        this.quoteRepository = quoteRepository;
    }

    /** identity-service asks this before it deletes an account. */
    public long countUnfinished(String customerId) {
        return orderRepository.countByCustomerIdAndStatusNotIn(customerId, FINISHED_ORDERS)
                + returnRepository.countByCustomerIdAndStatusNotIn(customerId, FINISHED_RETURNS);
    }

    /**
     * The orders stay, because a shop must keep its sales for the bookkeeping. The random customer id stays too,
     * but nobody can find a person with it any more.
     */
    @Transactional
    public void deletePersonalData(String customerId) {
        if (countUnfinished(customerId) > 0) {
            // The customer ordered in the same moment. We need the address to send the parcel, so an admin
            // finds this under "Failed messages" and sends it again when the order is finished
            throw new IllegalStateException("A deleted customer still has an order or return that is not finished");
        }
        List<Order> orders = orderRepository.findByCustomerId(customerId);
        orders.forEach(Order::removePersonalData);
        returnRepository.findByCustomerId(customerId).forEach(OrderReturn::removePersonalData);
        quoteRepository.removePersonalData(customerId);
        log.info("Removed the name and address from {} orders of a deleted customer", orders.size());
    }
}
