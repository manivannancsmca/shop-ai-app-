package com.shop.order.api;

import com.shop.order.application.QuoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuoteController {

    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @PostMapping("/api/quotes")
    @ResponseStatus(HttpStatus.CREATED)
    public QuoteResponse create(@AuthenticationPrincipal Jwt login,
                                @Valid @RequestBody CreateQuoteRequest request) {
        return QuoteResponse.from(quoteService.createQuote(
                login.getSubject(), request.items(), request.address(), request.delivery(), request.couponCode()));
    }

    @GetMapping("/api/quotes/{id}")
    public QuoteResponse get(@AuthenticationPrincipal Jwt login, @PathVariable String id) {
        return QuoteResponse.from(quoteService.getQuote(login.getSubject(), id));
    }
}
