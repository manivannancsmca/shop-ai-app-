package com.shop.cart.application;

import org.springframework.stereotype.Service;

/** What happens when a customer deletes the account. */
@Service
public class CustomerDataService {

    private final CartRepository cartRepository;
    private final WishlistRepository wishlistRepository;

    public CustomerDataService(CartRepository cartRepository, WishlistRepository wishlistRepository) {
        this.cartRepository = cartRepository;
        this.wishlistRepository = wishlistRepository;
    }

    public void deletePersonalData(String customerId) {
        cartRepository.delete(CartService.customerCart(customerId));
        wishlistRepository.delete(customerId);
    }
}
