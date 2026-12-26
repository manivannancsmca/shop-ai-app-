package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.DeliverySlot;
import com.shop.order.domain.Order;
import com.shop.order.domain.Quote;
import com.shop.order.domain.ShopTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** What a customer can do with orders. */
@Service
public class OrderService {

    private final QuoteRepository quoteRepository;
    private final OrderRepository orderRepository;
    private final CouponRepository couponRepository;
    private final CouponService couponService;
    private final DeliveryWindowRepository deliveryWindowRepository;
    private final DeliveryService deliveryService;
    private final OrderEventService orderEventService;

    public OrderService(QuoteRepository quoteRepository, OrderRepository orderRepository,
                        CouponRepository couponRepository, CouponService couponService,
                        DeliveryWindowRepository deliveryWindowRepository, DeliveryService deliveryService,
                        OrderEventService orderEventService) {
        this.quoteRepository = quoteRepository;
        this.orderRepository = orderRepository;
        this.couponRepository = couponRepository;
        this.couponService = couponService;
        this.deliveryWindowRepository = deliveryWindowRepository;
        this.deliveryService = deliveryService;
        this.orderEventService = orderEventService;
    }

    /**
     * Saves the order and the OrderPlaced event. The stock is reserved a moment later
     * by inventory-service, so the status is PLACED when we answer.
     */
    @Transactional
    public Order placeOrder(String customerId, String quoteId, String idempotencyKey) {
        Quote quote = quoteRepository.findAndLock(quoteId, customerId)
                .orElseThrow(() -> new NotFoundException("Quote " + quoteId + " was not found."));

        if (quote.getCouponCode() != null) {
            // Only one order at a time can use this coupon. The lock must come before we read any order: MySQL
            // shows a transaction the data from its first normal read, so later we would miss a new order.
            couponRepository.findAndLock(quote.getCouponCode());
        }
        DeliverySlot delivery = quote.getDelivery();
        if (delivery != null) {
            // The same for the last place of a delivery time. Always after the coupon, so two orders never wait
            // for each other
            deliveryWindowRepository.findAndLock(delivery.windowId());
        }

        // The customer clicked twice: return the order from the first click
        Optional<Order> existing = orderRepository.findByQuoteId(quoteId);
        if (existing.isPresent()) {
            if (existing.get().getIdempotencyKey().equals(idempotencyKey)) {
                return loadLists(existing.get());
            }
            throw new BusinessRuleException("QUOTE_ALREADY_USED", "An order was already placed from this quote.");
        }
        if (orderRepository.existsByCustomerIdAndIdempotencyKey(customerId, idempotencyKey)) {
            throw new BusinessRuleException("IDEMPOTENCY_KEY_ALREADY_USED",
                    "This Idempotency-Key belongs to another order. Use a new key for a new order.");
        }
        if (quote.isExpired()) {
            throw new BusinessRuleException("QUOTE_EXPIRED", "This offer has expired. Please check the price again.");
        }

        if (quote.getCouponCode() != null) {
            // Again, because somebody could use it up since the quote, or an admin stopped it
            couponService.check(couponService.find(quote.getCouponCode()), customerId, quote.getItems());
        }

        if (delivery != null) {
            // Again, because it can be full now, or it is after 6 pm
            deliveryService.check(delivery.windowId(), delivery.day(), quote.getAddress().pinCode(), ShopTime.now());
        }

        Order order = orderRepository.saveAndFlush(new Order(quote, idempotencyKey)); // flush gives us the order id
        orderEventService.saveEvent("OrderPlaced", order, null);
        return order;
    }

    @Transactional
    public Order cancelOrder(String customerId, Long orderId) {
        Order order = findOrder(customerId, orderId);
        String reason = "You cancelled the order.";
        order.cancel(reason);
        orderEventService.saveEvent("OrderCancelled", order, reason);
        return order;
    }

    @Transactional(readOnly = true)
    public Order getOrder(String customerId, Long orderId) {
        return findOrder(customerId, orderId);
    }

    @Transactional(readOnly = true)
    public Page<Order> listOrders(String customerId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").descending());
        Page<Order> orders = orderRepository.findByCustomerId(customerId, pageRequest);
        orders.forEach(this::loadLists);
        return orders;
    }

    private Order findOrder(String customerId, Long orderId) {
        return orderRepository.findByIdAndCustomerId(orderId, customerId)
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
