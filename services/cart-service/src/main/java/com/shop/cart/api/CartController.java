package com.shop.cart.api;

import com.shop.cart.application.CartService;
import com.shop.cart.domain.Cart;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Whose cart is it?
 * - A customer: we use the id from the login token.
 * - A guest: we use a random id from a cookie. The cookie is created with the first product.
 * "login" is null for a guest, and "guestId" is null when there is no cookie.
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private static final String COOKIE = "guest_cart";

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse get(@AuthenticationPrincipal Jwt login,
                            @CookieValue(name = COOKIE, required = false) String guestId) {
        if (login == null && guestId == null) {
            return CartResponse.from(new Cart(List.of()));
        }
        return CartResponse.from(cartService.getCart(cartId(login, guestId)));
    }

    /** Adds a product or changes its quantity. */
    @PutMapping("/items/{productId}")
    public ResponseEntity<CartResponse> setQuantity(@AuthenticationPrincipal Jwt login,
                                                    @CookieValue(name = COOKIE, required = false) String guestId,
                                                    @PathVariable Long productId,
                                                    @Valid @RequestBody SetQuantityRequest request) {
        if (login != null) {
            Cart cart = cartService.setQuantity(cartId(login, null), productId, request.quantity());
            return ResponseEntity.ok(CartResponse.from(cart));
        }

        String id = guestId != null ? guestId : UUID.randomUUID().toString();
        Cart cart = cartService.setQuantity(cartId(null, id), productId, request.quantity());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(id, Duration.ofDays(7)))
                .body(CartResponse.from(cart));
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(@AuthenticationPrincipal Jwt login,
                                   @CookieValue(name = COOKIE, required = false) String guestId,
                                   @PathVariable Long productId) {
        if (login == null && guestId == null) {
            return CartResponse.from(new Cart(List.of()));
        }
        return CartResponse.from(cartService.removeItem(cartId(login, guestId), productId));
    }

    /** The browser calls this once, right after login. */
    @PostMapping("/merge")
    public ResponseEntity<CartResponse> merge(@AuthenticationPrincipal Jwt login,
                                              @CookieValue(name = COOKIE, required = false) String guestId) {
        Cart cart = guestId == null
                ? cartService.getCart(cartId(login, null))
                : cartService.mergeGuestCart(guestId, login.getSubject());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)) // deletes the cookie
                .body(CartResponse.from(cart));
    }

    private String cartId(Jwt login, String guestId) {
        return login != null ? CartService.customerCart(login.getSubject()) : CartService.guestCart(guestId);
    }

    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)      // JavaScript cannot read it
                .secure(true)        // only over HTTPS (browsers also allow localhost)
                .sameSite("Strict")  // other websites cannot use it
                .path("/api/cart")   // sent only to this controller
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
