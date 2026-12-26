package com.shop.cart.application;

import com.shop.cart.domain.BusinessRuleException;
import com.shop.cart.domain.ProductCopy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WishlistServiceTest {

    private static final ProductCopy LAPTOP = product(1L, "PUBLISHED");
    private static final ProductCopy OLD_PHONE = product(2L, "RETIRED");

    private final WishlistRepository wishlists = mock(WishlistRepository.class);
    private final ProductCopyRepository products = mock(ProductCopyRepository.class);
    private final WishlistService service = new WishlistService(wishlists, products);

    @BeforeEach
    void setUp() {
        when(products.find(1L)).thenReturn(Optional.of(LAPTOP));
        when(products.find(2L)).thenReturn(Optional.of(OLD_PHONE));
    }

    @Test
    void aProductThatIsNoLongerSoldStaysInTheList() {
        when(wishlists.find("ann")).thenReturn(List.of(2L, 1L));

        assertEquals(List.of(OLD_PHONE, LAPTOP), service.getProducts("ann"));
    }

    @Test
    void butItCannotBeAdded() {
        assertThrows(NotFoundException.class, () -> service.add("ann", 2L));
        assertThrows(NotFoundException.class, () -> service.add("ann", 99L));
    }

    @Test
    void aFullListAcceptsOnlyProductsThatAreAlreadyThere() {
        when(wishlists.find("ann")).thenReturn(LongStream.rangeClosed(101, 150).boxed().toList());
        assertThrows(BusinessRuleException.class, () -> service.add("ann", 1L));

        when(wishlists.find("bob")).thenReturn(LongStream.rangeClosed(1, 50).boxed().toList());
        service.add("bob", 1L);
        verify(wishlists).add("bob", 1L);
    }

    private static ProductCopy product(Long id, String status) {
        return new ProductCopy(id, "SKU-" + id, "Product " + id, new BigDecimal("1000"), "INR", status, 1, null);
    }
}
