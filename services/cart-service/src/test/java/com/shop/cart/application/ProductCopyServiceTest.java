package com.shop.cart.application;

import com.shop.cart.domain.ProductCopy;
import com.shop.events.ProductEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductCopyServiceTest {

    private final ProductCopyRepository products = mock(ProductCopyRepository.class);
    private final WishlistRepository wishlists = mock(WishlistRepository.class);
    private final PriceDropSender priceDrops = mock(PriceDropSender.class);
    private final ProductCopyService service = new ProductCopyService(products, wishlists, priceDrops);

    @BeforeEach
    void weHaveVersion5WithoutAPhoto() {
        when(products.find(1L)).thenReturn(Optional.of(copy(5, null)));
        when(wishlists.findCustomersWith(1L)).thenReturn(Set.of("ann"));
    }

    @Test
    void anOlderEventIsSkipped() {
        service.apply(event(4, "old-photo"));

        verify(products, never()).save(any());
    }

    @Test
    void theSameEventAgainAddsTheMissingPhoto() {
        service.apply(event(5, "photo-1"));

        verify(products).save(copy(5, "photo-1"));
    }

    @Test
    void anEventWithoutAPhotoRemovesThePhoto() {
        when(products.find(1L)).thenReturn(Optional.of(copy(5, "photo-1")));

        service.apply(event(6, null));

        verify(products).save(copy(6, null));
    }

    @Test
    void aLowerPriceIsSentBeforeWeForgetTheOldPrice() {
        ProductEvent event = event(6, null);
        when(event.getPrice()).thenReturn(new BigDecimal("99.0000"));

        service.apply(event);

        InOrder order = inOrder(priceDrops, products);
        order.verify(priceDrops).send(eq("ann"), eq(copy(5, null)), any());
        order.verify(products).save(any());
    }

    @Test
    void theSameOrAHigherPriceIsNotSent() {
        service.apply(event(6, null));
        ProductEvent higher = event(7, null);
        when(higher.getPrice()).thenReturn(new BigDecimal("130.0000"));
        service.apply(higher);

        verify(priceDrops, never()).send(any(), any(), any());
    }

    @Test
    void aProductThatIsNoLongerSoldIsNotSent() {
        ProductEvent event = event(6, null);
        when(event.getPrice()).thenReturn(new BigDecimal("99.0000"));
        when(event.getStatus()).thenReturn("RETIRED");

        service.apply(event);

        verify(priceDrops, never()).send(any(), any(), any());
    }

    private ProductCopy copy(long version, String photoId) {
        return new ProductCopy(1L, "SKU-1", "Apples", new BigDecimal("120.0000"), "INR", "PUBLISHED", version, photoId);
    }

    private ProductEvent event(long version, String photoId) {
        ProductEvent event = mock(ProductEvent.class);
        when(event.getProductId()).thenReturn(1L);
        when(event.getSku()).thenReturn("SKU-1");
        when(event.getName()).thenReturn("Apples");
        when(event.getPrice()).thenReturn(new BigDecimal("120.0000"));
        when(event.getCurrency()).thenReturn("INR");
        when(event.getStatus()).thenReturn("PUBLISHED");
        when(event.getVersion()).thenReturn(version);
        when(event.getPhotoId()).thenReturn(photoId);
        return event;
    }
}
