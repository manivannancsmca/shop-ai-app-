package com.shop.order.application;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** What an admin can do with orders: find the paid ones, pack them, send them, mark them as delivered, and cancel them. */
@Service
public class ShippingService {

    /** The columns that can sort the list of orders. */
    static final String[] SORT_COLUMNS = {"id", "address.fullName", "placedAt", "total", "status"};

    private final OrderRepository orderRepository;
    private final OrderEventService orderEventService;

    public ShippingService(OrderRepository orderRepository, OrderEventService orderEventService) {
        this.orderRepository = orderRepository;
        this.orderEventService = orderEventService;
    }

    /** A filter that is null is not used. */
    @Transactional(readOnly = true)
    public Page<Order> listOrders(OrderStatus status, String customerId, ListOptions options, int page, int size) {
        Sort usual = Sort.by("id");
        if (status == null) {
            usual = usual.descending(); // with a status, the oldest order comes first, because it has waited the longest
        }
        PageRequest pageRequest = PageRequest.of(page, size, options.toSort(usual, "id", SORT_COLUMNS));
        Page<Order> orders = orderRepository.search(status, customerId, options.start(), options.end(),
                options.minPrice(), options.maxPrice(), pageRequest);
        orders.forEach(this::loadLists);
        return orders;
    }

    /** What our team brings in one window on one day. Without the cancelled orders. */
    @Transactional(readOnly = true)
    public Page<Order> listDeliveries(Long windowId, LocalDate day, int page, int size) {
        Page<Order> orders = orderRepository.findByDeliveryWindowIdAndDeliveryDayAndStatusNotIn(windowId, day,
                DeliveryService.CANCELLED, PageRequest.of(page, size, Sort.by("id")));
        orders.forEach(this::loadLists);
        return orders;
    }

    /** This step is only for the customer, who sees that the order moves on. */
    @Transactional
    public Order pack(Long orderId) {
        Order order = findOrder(orderId);
        order.pack();
        orderEventService.saveEvent("OrderPacked", order, null);
        return order;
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

    @Transactional
    public Order cancel(Long orderId) {
        Order order = findOrder(orderId);
        String reason = "The shop cancelled your order.";
        order.cancel(reason);
        orderEventService.saveEvent("OrderCancelled", order, reason);
        return order;
    }

    @Transactional(readOnly = true)
    public Order getOrder(Long orderId) {
        return findOrder(orderId);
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
