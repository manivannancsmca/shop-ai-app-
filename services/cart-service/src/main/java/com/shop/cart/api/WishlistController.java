package com.shop.cart.api;

import com.shop.cart.application.WishlistService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Only for customers who are signed in. Every answer is the whole list, so the page needs no second call. */
@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public WishlistResponse get(@AuthenticationPrincipal Jwt login) {
        return WishlistResponse.from(wishlistService.getProducts(login.getSubject()));
    }

    @PutMapping("/items/{productId}")
    public WishlistResponse add(@AuthenticationPrincipal Jwt login, @PathVariable Long productId) {
        return WishlistResponse.from(wishlistService.add(login.getSubject(), productId));
    }

    @DeleteMapping("/items/{productId}")
    public WishlistResponse remove(@AuthenticationPrincipal Jwt login, @PathVariable Long productId) {
        return WishlistResponse.from(wishlistService.remove(login.getSubject(), productId));
    }
}
