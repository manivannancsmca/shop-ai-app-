package com.shop.order.api;

import com.shop.order.application.ReturnService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The returns of a customer. The customer id always comes from the login token. */
@RestController
@RequestMapping("/api/orders/{orderId}/returns")
public class ReturnController {

    private final ReturnService returnService;

    public ReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    @GetMapping
    public OrderReturnsResponse list(@AuthenticationPrincipal Jwt login, @PathVariable Long orderId) {
        List<ReturnResponse> returns = returnService.listReturns(login.getSubject(), orderId).stream()
                .map(ReturnResponse::from).toList();
        return new OrderReturnsResponse(returnService.getLastMomentToReturn(login.getSubject(), orderId), returns);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse request(@AuthenticationPrincipal Jwt login, @PathVariable Long orderId,
                                  @Valid @RequestBody RequestReturnRequest request) {
        return ReturnResponse.from(returnService.requestReturn(
                login.getSubject(), orderId, request.productId(), request.quantity(), request.reason()));
    }

    /** PUT, because the customer can send it again to correct a wrong number. */
    @PutMapping("/{returnId}/parcel")
    public ReturnResponse markSent(@AuthenticationPrincipal Jwt login, @PathVariable Long orderId,
                                   @PathVariable Long returnId, @Valid @RequestBody SendReturnRequest request) {
        return ReturnResponse.from(returnService.markSent(
                login.getSubject(), orderId, returnId, request.courier(), request.trackingNumber()));
    }

    @DeleteMapping("/{returnId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal Jwt login, @PathVariable Long orderId, @PathVariable Long returnId) {
        returnService.cancelReturn(login.getSubject(), orderId, returnId);
    }
}
