package com.shop.order.api;

import com.shop.order.application.OrderService;
import com.shop.order.domain.Order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The customer id always comes from the login token, so nobody can use the id of somebody else. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 202 Accepted means: we have your order, but we are still working on it.
     * The browser asks GET /api/orders/{id} for the progress.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public OrderResponse place(@AuthenticationPrincipal Jwt login,
                               @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
                               @Valid @RequestBody PlaceOrderRequest request) {
        return OrderResponse.from(orderService.placeOrder(login.getSubject(), request.quoteId(), idempotencyKey));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@AuthenticationPrincipal Jwt login,
                             @PathVariable Long id) {
        return OrderResponse.from(orderService.getOrder(login.getSubject(), id));
    }

    @GetMapping
    public OrderPageResponse list(@AuthenticationPrincipal Jwt login,
                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<Order> result = orderService.listOrders(login.getSubject(), page, size);
        List<OrderResponse> orders = result.getContent().stream().map(OrderResponse::from).toList();
        return new OrderPageResponse(orders, page, size, result.getTotalElements());
    }

    @PostMapping("/{id}/cancellation")
    public OrderResponse cancel(@AuthenticationPrincipal Jwt login,
                                @PathVariable Long id) {
        return OrderResponse.from(orderService.cancelOrder(login.getSubject(), id));
    }
}
