package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What an admin can do with orders: find the paid ones, send them, and mark them as delivered. */
@Service
public class ShippingService {

    private final OrderRepository orderRepository;
    private final OrderEventService orderEventService;

    public ShippingService(OrderRepository orderRepository, OrderEventService orderEventService) {
        this.orderRepository = orderRepository;
        this.orderEventService = orderEventService;
    }

    /** The oldest order comes first, because it has waited the longest. */
    @Transactional(readOnly = true)
    public Page<Order> listOrders(OrderStatus status, int page, int size) {
        Page<Order> orders = orderRepository.findByStatus(status, PageRequest.of(page, size, Sort.by("id")));
        orders.forEach(this::loadLists);
        return orders;
    }

    /**
     * If the customer cancels at the same moment, only one of the two changes is saved.
     * The other one gets an error, because of @Version in Order.
     */
    @Transactional
    public Order ship(Long orderId, String courier, String trackingNumber) {
        Order order = findOrder(orderId);
        order.ship(courier, trackingNumber);
        orderEventService.saveEvent("OrderShipped", order, null);
        return order;
    }

    @Transactional
    public Order markDelivered(Long orderId) {
        Order order = findOrder(orderId);
        order.markDelivered();
        orderEventService.saveEvent("OrderDelivered", order, null);
        return order;
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .map(this::loadLists)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " was not found."));
    }

    /** JPA loads lists only when we use them. Use them now, before the transaction ends. */
    private Order loadLists(Order order) {
        order.getItems().size();
        order.getHistory().size();
        return order;
    }
}
