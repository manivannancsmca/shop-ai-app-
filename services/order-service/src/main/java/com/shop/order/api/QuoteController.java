package com.shop.order.api;

import com.shop.order.application.QuoteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuoteController {

    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    // TODO login phase: take the customer id from the login token. A header can be faked by anyone.
    @PostMapping("/api/quotes")
    @ResponseStatus(HttpStatus.CREATED)
    public QuoteResponse create(@RequestHeader("X-Customer-Id") @NotBlank @Size(max = 50) String customerId,
                                @Valid @RequestBody CreateQuoteRequest request) {
        return QuoteResponse.from(quoteService.createQuote(customerId, request.items(), request.address()));
    }
}
