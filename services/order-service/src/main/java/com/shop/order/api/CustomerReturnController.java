package com.shop.order.api;

import com.shop.order.application.ReturnService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The returns of all orders of a customer. "Ask Kadai" uses it for "Where is my return?". */
@RestController
public class CustomerReturnController {

    private final ReturnService returnService;

    public CustomerReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    /** The last 10 returns, the newest first. The customer id always comes from the login token. */
    @GetMapping("/api/orders/returns")
    public List<ReturnResponse> listLastReturns(@AuthenticationPrincipal Jwt login) {
        return returnService.listLastReturns(login.getSubject()).stream().map(ReturnResponse::from).toList();
    }
}
