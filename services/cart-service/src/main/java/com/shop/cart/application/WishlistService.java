package com.shop.cart.application;

import com.shop.cart.domain.BusinessRuleException;
import com.shop.cart.domain.ProductCopy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/** Products that a customer likes, but does not buy yet. */
@Service
public class WishlistService {

    private static final int MAX_PRODUCTS = 50;

    private final WishlistRepository wishlistRepository;
    private final ProductCopyRepository productCopyRepository;

    public WishlistService(WishlistRepository wishlistRepository, ProductCopyRepository productCopyRepository) {
        this.wishlistRepository = wishlistRepository;
        this.productCopyRepository = productCopyRepository;
    }

    /** With the name and the price of now. A product that is no longer sold stays in the list. */
    public List<ProductCopy> getProducts(String customerId) {
        return wishlistRepository.find(customerId).stream()
                .map(productCopyRepository::find)
                .flatMap(Optional::stream)
                .toList();
    }

    /** Doing this twice gives the same list. */
    public List<ProductCopy> add(String customerId, Long productId) {
        productCopyRepository.find(productId)
                .filter(ProductCopy::canBeBought)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " was not found."));
        List<Long> productIds = wishlistRepository.find(customerId);
        if (!productIds.contains(productId) && productIds.size() >= MAX_PRODUCTS) {
            throw new BusinessRuleException("WISHLIST_FULL",
                    "A wishlist can have " + MAX_PRODUCTS + " products. Please remove one first.");
        }
        wishlistRepository.add(customerId, productId);
        return getProducts(customerId);
    }

    public List<ProductCopy> remove(String customerId, Long productId) {
        wishlistRepository.remove(customerId, productId);
        return getProducts(customerId);
    }
}
