package com.shop.cart.application;

import com.shop.cart.domain.BusinessRuleException;
import com.shop.cart.domain.Cart;
import com.shop.cart.domain.CartItem;
import com.shop.cart.domain.ProductCopy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What a customer or a guest can do with a cart. The cart does not reserve any stock. */
@Service
public class CartService {

    /** order-service accepts 10 different products in one order */
    private static final int MAX_PRODUCTS = 10;

    private final CartRepository cartRepository;
    private final ProductCopyRepository productCopyRepository;
    private final Duration customerValidFor;
    private final Duration guestValidFor;

    public CartService(CartRepository cartRepository, ProductCopyRepository productCopyRepository,
                       @Value("${cart.customer-valid-for}") Duration customerValidFor,
                       @Value("${cart.guest-valid-for}") Duration guestValidFor) {
        this.cartRepository = cartRepository;
        this.productCopyRepository = productCopyRepository;
        this.customerValidFor = customerValidFor;
        this.guestValidFor = guestValidFor;
    }

    public static String customerCart(String customerId) {
        return "customer:" + customerId;
    }

    public static String guestCart(String guestId) {
        return "guest:" + guestId;
    }

    public Cart getCart(String cartId) {
        List<CartItem> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : cartRepository.find(cartId).entrySet()) {
            Optional<ProductCopy> product = productCopyRepository.find(entry.getKey());
            if (product.isPresent()) {
                ProductCopy found = product.get();
                items.add(new CartItem(found.id(), found.sku(), found.name(), found.price(),
                        entry.getValue(), found.canBeBought(), found.photoId()));
            }
        }
        return new Cart(items);
    }

    /** Adds the product, or changes its quantity. Doing this twice gives the same cart. */
    public Cart setQuantity(String cartId, Long productId, int quantity) {
        ProductCopy product = productCopyRepository.find(productId)
                .orElseThrow(() -> new NotFoundException("Product " + productId + " was not found."));
        if (!product.canBeBought()) {
            throw new BusinessRuleException("PRODUCT_NOT_AVAILABLE", product.name() + " is no longer sold.");
        }

        Map<Long, Integer> quantities = cartRepository.find(cartId);
        if (!quantities.containsKey(productId) && quantities.size() >= MAX_PRODUCTS) {
            throw new BusinessRuleException("CART_FULL",
                    "A cart can have " + MAX_PRODUCTS + " different products.");
        }
        cartRepository.setQuantity(cartId, productId, quantity, validFor(cartId));
        return getCart(cartId);
    }

    public Cart removeItem(String cartId, Long productId) {
        cartRepository.removeItems(cartId, List.of(productId));
        return getCart(cartId);
    }

    /**
     * After login: moves the items of the guest cart into the customer's cart.
     * If a product is in both carts, we keep the larger quantity. We do not add them together,
     * so nothing goes wrong if the browser sends this call twice.
     */
    public Cart mergeGuestCart(String guestId, String customerId) {
        String customerCart = customerCart(customerId);
        Map<Long, Integer> quantities = cartRepository.find(customerCart);

        for (Map.Entry<Long, Integer> guestItem : cartRepository.find(guestCart(guestId)).entrySet()) {
            Long productId = guestItem.getKey();
            if (!quantities.containsKey(productId) && quantities.size() >= MAX_PRODUCTS) {
                continue; // the customer's cart is full
            }
            int quantity = Math.max(guestItem.getValue(), quantities.getOrDefault(productId, 0));
            quantities.put(productId, quantity);
            cartRepository.setQuantity(customerCart, productId, quantity, customerValidFor);
        }
        // Delete last. If we crash before this line, the guest cart is still there
        cartRepository.delete(guestCart(guestId));
        return getCart(customerCart);
    }

    /** The customer ordered these products, so they leave the cart. */
    public void removeOrderedItems(String customerId, List<Long> productIds) {
        cartRepository.removeItems(customerCart(customerId), productIds);
    }

    private Duration validFor(String cartId) {
        return cartId.startsWith("customer:") ? customerValidFor : guestValidFor;
    }
}
