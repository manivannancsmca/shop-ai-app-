package com.shop.order.api;

import com.shop.order.application.ShippingService;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Packing and shipping. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final ShippingService shippingService;

    public AdminOrderController(ShippingService shippingService) {
        this.shippingService = shippingService;
    }

    /** Without a status, this is the list of orders to pack. */
    @GetMapping
    public OrderPageResponse list(@RequestParam(defaultValue = "CONFIRMED") OrderStatus status,
                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<Order> result = shippingService.listOrders(status, page, size);
        List<OrderResponse> orders = result.getContent().stream().map(OrderResponse::from).toList();
        return new OrderPageResponse(orders, page, size, result.getTotalElements());
    }

    @PostMapping("/{id}/shipment")
    public OrderResponse ship(@PathVariable Long id, @Valid @RequestBody ShipOrderRequest request) {
        return OrderResponse.from(shippingService.ship(id, request.courier(), request.trackingNumber()));
    }

    @PostMapping("/{id}/delivery")
    public OrderResponse deliver(@PathVariable Long id) {
        return OrderResponse.from(shippingService.markDelivered(id));
    }
}
