package com.shop.order.api;

import com.shop.order.application.ListOptions;
import com.shop.order.application.OrderSearchService;
import com.shop.order.application.SagaHistoryService;
import com.shop.order.application.ShippingService;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Packing, shipping and refunds. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final ShippingService shippingService;
    private final OrderSearchService orderSearchService;
    private final SagaHistoryService sagaHistoryService;

    public AdminOrderController(ShippingService shippingService, OrderSearchService orderSearchService,
                                SagaHistoryService sagaHistoryService) {
        this.shippingService = shippingService;
        this.orderSearchService = orderSearchService;
        this.sagaHistoryService = sagaHistoryService;
    }

    /** Without a filter, this is the list of all orders. The orders to pack have the status CONFIRMED. */
    @GetMapping
    public OrderPageResponse list(@RequestParam(required = false) OrderStatus status,
                                  @RequestParam(required = false) String customerId,
                                  @Valid @ParameterObject ListOptions options,
                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return toResponse(shippingService.listOrders(status, customerId, options, page, size), page, size);
    }

    /**
     * POST and not GET, because the text can be a name or a mobile number. The address of a call is written
     * into logs and traces, and personal data must not be there. The body is not written anywhere.
     */
    @PostMapping("/search")
    public OrderSearchResponse search(@Valid @RequestBody SearchOrdersRequest request) {
        OrderSearchService.Result result = orderSearchService.search(
                request.text(), request.status(), request.options(), request.page(), request.size());
        List<OrderResponse> orders = result.orders().stream().map(OrderResponse::from).toList();
        return new OrderSearchResponse(orders, request.page(), request.size(), result.total(), result.hasMore());
    }

    /** Orders that wait much too long for another service, for example because it is not running. */
    @GetMapping("/stuck")
    public OrderPageResponse listStuck(@RequestParam(defaultValue = "0") @Min(0) int page,
                                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return toResponse(sagaHistoryService.listStuck(page, size), page, size);
    }

    /** What our team brings at one delivery time. */
    @GetMapping("/deliveries")
    public OrderPageResponse listDeliveries(@RequestParam Long windowId, @RequestParam LocalDate day,
                                            @RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return toResponse(shippingService.listDeliveries(windowId, day, page, size), page, size);
    }

    private OrderPageResponse toResponse(Page<Order> result, int page, int size) {
        List<OrderResponse> orders = result.getContent().stream().map(OrderResponse::from).toList();
        return new OrderPageResponse(orders, page, size, result.getTotalElements());
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id) {
        return OrderResponse.from(shippingService.getOrder(id));
    }

    /** Every event about this order, and what it waits for now. */
    @GetMapping("/{id}/saga")
    public SagaResponse getSaga(@PathVariable Long id) {
        return SagaResponse.from(sagaHistoryService.getSaga(id));
    }

    @PostMapping("/{id}/packing")
    public OrderResponse pack(@PathVariable Long id) {
        return OrderResponse.from(shippingService.pack(id));
    }

    @PostMapping("/{id}/shipment")
    public OrderResponse ship(@PathVariable Long id, @Valid @RequestBody ShipOrderRequest request) {
        return OrderResponse.from(shippingService.ship(id, request.courier(), request.trackingNumber()));
    }

    @PostMapping("/{id}/delivery")
    public OrderResponse deliver(@PathVariable Long id) {
        return OrderResponse.from(shippingService.markDelivered(id));
    }

    /** If the order is paid, payment-service sends the money back. */
    @PostMapping("/{id}/cancellation")
    public OrderResponse cancel(@PathVariable Long id) {
        return OrderResponse.from(shippingService.cancel(id));
    }
}
