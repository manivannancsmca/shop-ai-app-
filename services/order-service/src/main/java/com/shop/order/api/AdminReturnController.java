package com.shop.order.api;

import com.shop.order.application.ListOptions;
import com.shop.order.application.ReturnService;
import com.shop.order.domain.OrderReturn;
import com.shop.order.domain.ReturnStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** An admin decides about returns. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/returns")
public class AdminReturnController {

    private final ReturnService returnService;

    public AdminReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    /** q = a return number, an order number, or words from the product name, the reason and the tracking number. */
    @GetMapping
    public ReturnPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                   @RequestParam(required = false) ReturnStatus status,
                                   @Valid @ParameterObject ListOptions options,
                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<OrderReturn> result = returnService.listAllReturns(q, status, options, page, size);
        List<ReturnResponse> returns = result.getContent().stream().map(ReturnResponse::from).toList();
        return new ReturnPageResponse(returns, page, size, result.getTotalElements());
    }

    @PostMapping("/{id}/accept")
    public ReturnResponse accept(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return ReturnResponse.from(returnService.accept(id, request.version()));
    }

    @PostMapping("/{id}/refuse")
    public ReturnResponse refuse(@PathVariable Long id, @Valid @RequestBody RefuseReturnRequest request) {
        return ReturnResponse.from(returnService.refuse(id, request.version(), request.answer()));
    }

    /** The product arrived. The money goes back, and the pieces that are not damaged go into the stock. */
    @PostMapping("/{id}/receive")
    public ReturnResponse receive(@PathVariable Long id, @Valid @RequestBody ReceiveReturnRequest request) {
        return ReturnResponse.from(returnService.receive(id, request.version(), request.damagedQuantity()));
    }
}
