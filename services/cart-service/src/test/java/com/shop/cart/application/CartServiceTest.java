package com.shop.cart.application;

import com.shop.cart.domain.BusinessRuleException;
import com.shop.cart.domain.Cart;
import com.shop.cart.domain.ProductCopy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CartServiceTest {

    private static final Duration CUSTOMER_TIME = Duration.ofDays(30);
    private static final Duration GUEST_TIME = Duration.ofDays(7);

    private final CartRepository carts = mock(CartRepository.class);
    private final ProductCopyRepository products = mock(ProductCopyRepository.class);
    private final CartService service = new CartService(carts, products, CUSTOMER_TIME, GUEST_TIME);

    @BeforeEach
    void setUp() {
        when(products.find(1L)).thenReturn(Optional.of(product(1L, "57990", "PUBLISHED")));
        when(products.find(2L)).thenReturn(Optional.of(product(2L, "2199", "RETIRED")));
    }

    @Test
    void totalCountsOnlyProductsThatCanBeBought() {
        when(carts.find("customer:ann")).thenReturn(cart(Map.of(1L, 2, 2L, 1)));

        Cart cart = service.getCart("customer:ann");

        assertEquals(2, cart.items().size());
        assertEquals("photo-1", cart.items().getFirst().photoId());
        assertEquals(new BigDecimal("115980"), cart.getTotal()); // 2 * 57990
    }

    @Test
    void retiredProductCannotBeAdded() {
        assertThrows(BusinessRuleException.class, () -> service.setQuantity("customer:ann", 2L, 1));
        verify(carts, never()).setQuantity(any(), any(), anyInt(), any());
    }

    @Test
    void guestCartExpiresEarlier() {
        when(carts.find("guest:g1")).thenReturn(cart(Map.of()));

        service.setQuantity("guest:g1", 1L, 3);

        verify(carts).setQuantity("guest:g1", 1L, 3, GUEST_TIME);
    }

    @Test
    void mergeKeepsTheLargerQuantityAndDeletesTheGuestCart() {
        when(carts.find("customer:ann")).thenReturn(cart(Map.of(1L, 1)));
        when(carts.find("guest:g1")).thenReturn(cart(Map.of(1L, 4)));

        service.mergeGuestCart("g1", "ann");

        verify(carts).setQuantity("customer:ann", 1L, 4, CUSTOMER_TIME);
        verify(carts).delete("guest:g1");
    }

    @Test
    void cartHasAtMostTenProducts() {
        Map<Long, Integer> full = cart(Map.of());
        for (long id = 101; id <= 110; id++) {
            full.put(id, 1);
        }
        when(carts.find("customer:ann")).thenReturn(full);

        assertThrows(BusinessRuleException.class, () -> service.setQuantity("customer:ann", 1L, 1));
    }

    private Map<Long, Integer> cart(Map<Long, Integer> quantities) {
        return new TreeMap<>(quantities);
    }

    private ProductCopy product(Long id, String price, String status) {
        return new ProductCopy(id, "SKU-" + id, "Product " + id, new BigDecimal(price), "INR", status, 1, "photo-" + id);
    }
}
