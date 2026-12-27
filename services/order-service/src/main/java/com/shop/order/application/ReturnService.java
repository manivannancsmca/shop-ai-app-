package com.shop.order.application;

import com.shop.order.domain.BusinessRuleException;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderItem;
import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.ReturnStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Returns: the customer asks, an admin decides, the product comes back.
 * Then inventory-service puts it back into the stock and payment-service sends the money back.
 */
@Service
public class ReturnService {

    private final OrderRepository orderRepository;
    private final OrderReturnRepository returnRepository;
    private final OrderEventService orderEventService;
    private final Duration returnPeriod;

    public ReturnService(OrderRepository orderRepository, OrderReturnRepository returnRepository,
                         OrderEventService orderEventService, @Value("${order.return-period}") Duration returnPeriod) {
        this.orderRepository = orderRepository;
        this.returnRepository = returnRepository;
        this.orderEventService = orderEventService;
        this.returnPeriod = returnPeriod;
    }

    @Transactional
    public OrderReturn requestReturn(String customerId, Long orderId, Long productId, int quantity, String reason) {
        Order order = findOrder(customerId, orderId);
        Instant lastDay = lastMomentToReturn(order);
        if (lastDay == null) {
            throw new BusinessRuleException("NOT_DELIVERED", "You can return a product after it was delivered.");
        }
        if (Instant.now().isAfter(lastDay)) {
            throw new BusinessRuleException("RETURN_TOO_LATE",
                    "You can return a product only within " + returnPeriod.toDays() + " days after the delivery.");
        }
        OrderItem item = order.getItems().stream()
                .filter(orderItem -> orderItem.productId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Product " + productId + " is not in this order."));
        // Two clicks at the same moment: the UNIQUE rule in the database stops the second one
        if (returnRepository.existsByOrderIdAndProductId(orderId, productId)) {
            throw new BusinessRuleException("ALREADY_RETURNED", "You already asked to return this product.");
        }

        OrderReturn orderReturn = returnRepository.saveAndFlush(new OrderReturn(order, item, quantity, reason));
        orderEventService.saveReturnEvent("ReturnRequested", orderReturn);
        return orderReturn;
    }

    /**
     * We delete the return, so the customer can ask again later. The history of the order still shows it.
     * If the admin accepts it at the same moment, the version has changed, and one of the two gets an error.
     */
    @Transactional
    public void cancelReturn(String customerId, Long orderId, Long returnId) {
        OrderReturn orderReturn = findReturn(customerId, orderId, returnId);
        orderReturn.checkCanBeCancelled();
        orderEventService.saveReturnEvent("ReturnCancelled", orderReturn);
        returnRepository.delete(orderReturn);
    }

    /** The customer gave the parcel to a courier. The admin still has to say when it arrives. */
    @Transactional
    public OrderReturn markSent(String customerId, Long orderId, Long returnId, String courier, String trackingNumber) {
        OrderReturn orderReturn = findReturn(customerId, orderId, returnId);
        orderReturn.markSent(courier.strip(), trackingNumber.strip());
        return saveWithEvent("ReturnSent", orderReturn);
    }

    @Transactional(readOnly = true)
    public List<OrderReturn> listReturns(String customerId, Long orderId) {
        return returnRepository.findByOrderIdOrderById(findOrder(customerId, orderId).getId());
    }

    /** From all orders of the customer, the newest first. */
    @Transactional(readOnly = true)
    public List<OrderReturn> listLastReturns(String customerId) {
        return returnRepository.findTop10ByCustomerIdOrderByIdDesc(customerId);
    }

    /** Null if the order is not delivered. The website shows no form after this moment. */
    @Transactional(readOnly = true)
    public Instant getLastMomentToReturn(String customerId, Long orderId) {
        return lastMomentToReturn(findOrder(customerId, orderId));
    }

    /** For the admin. For the text, see ReturnFilter. A null status means all returns. The days are the days of the last change. */
    @Transactional(readOnly = true)
    public Page<OrderReturn> listAllReturns(String text, ReturnStatus status, ListOptions options, int page, int size) {
        // With a status, the oldest return comes first, because it has waited the longest
        Sort usual = status == null ? Sort.by("id").descending() : Sort.by("id");
        Sort sort = options.toSort(usual, "id", "id", "productName", "updatedAt", "refundAmount", "status");
        Specification<OrderReturn> filter = ReturnFilter.of(text, status)
                .and(options.onTheseDays("updatedAt")).and(options.withThesePrices("refundAmount"));
        return returnRepository.findAll(filter, PageRequest.of(page, size, sort));
    }

    @Transactional
    public OrderReturn accept(Long id, Long version) {
        OrderReturn orderReturn = findForChange(id, version);
        orderReturn.accept();
        return saveWithEvent("ReturnAccepted", orderReturn);
    }

    @Transactional
    public OrderReturn refuse(Long id, Long version, String answer) {
        OrderReturn orderReturn = findForChange(id, version);
        orderReturn.refuse(answer);
        return saveWithEvent("ReturnRefused", orderReturn);
    }

    /** From here the other services work alone, because of the event. Damaged pieces do not go back into the stock. */
    @Transactional
    public OrderReturn receive(Long id, Long version, int damagedQuantity) {
        OrderReturn orderReturn = findForChange(id, version);
        orderReturn.receive(damagedQuantity);
        return saveWithEvent("ReturnReceived", orderReturn);
    }

    private OrderReturn saveWithEvent(String eventType, OrderReturn orderReturn) {
        orderEventService.saveReturnEvent(eventType, orderReturn);
        return returnRepository.saveAndFlush(orderReturn); // flush now, so the answer has the new version
    }

    private Instant lastMomentToReturn(Order order) {
        Instant deliveredAt = order.getDeliveredAt();
        return deliveredAt == null ? null : deliveredAt.plus(returnPeriod);
    }

    private Order findOrder(String customerId, Long orderId) {
        return orderRepository.findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " was not found."));
    }

    private OrderReturn findReturn(String customerId, Long orderId, Long returnId) {
        return returnRepository.findByIdAndOrderIdAndCustomerId(returnId, orderId, customerId)
                .orElseThrow(() -> new NotFoundException("Return " + returnId + " was not found."));
    }

    private OrderReturn findForChange(Long id, Long version) {
        OrderReturn orderReturn = returnRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Return " + id + " was not found."));
        if (!orderReturn.getVersion().equals(version)) {
            throw new BusinessRuleException("STALE_VERSION", "This return was just changed. Please read it again.");
        }
        return orderReturn;
    }
}
