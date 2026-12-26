package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductMatch;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductMatchServiceTest {

    private final ProductMatchRepository matches = mock(ProductMatchRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final ProductMatchService service = new ProductMatchService(matches, products);

    @Test
    void theSmallerIdIsAlwaysFirst() {
        when(products.existsById(anyLong())).thenReturn(true);

        service.connect(8L, 3L);

        ArgumentCaptor<ProductMatch> saved = ArgumentCaptor.forClass(ProductMatch.class);
        verify(matches).save(saved.capture());
        assertEquals(3L, saved.getValue().getFirstId());
        assertEquals(8L, saved.getValue().getSecondId());
    }

    @Test
    void connectingTwiceChangesNothing() {
        when(matches.findByFirstIdAndSecondId(3L, 8L)).thenReturn(Optional.of(new ProductMatch(3L, 8L)));

        service.connect(8L, 3L);

        verify(matches, never()).save(any());
    }

    @Test
    void aProductDoesNotGoWithItself() {
        assertThrows(BusinessRuleException.class, () -> service.connect(3L, 3L));
    }

    @Test
    void anUnknownProductIsRefused() {
        assertThrows(NotFoundException.class, () -> service.connect(3L, 8L));
    }

    @Test
    void sixProductsAreEnough() {
        Product bread = product(1L, "Bread", true);
        when(products.existsById(anyLong())).thenReturn(true);
        when(products.findById(1L)).thenReturn(Optional.of(bread));
        when(matches.findByProduct(1L)).thenReturn(
                LongStream.rangeClosed(2, 7).mapToObj(id -> new ProductMatch(1L, id)).toList());
        when(products.findAllById(any())).thenReturn(
                LongStream.rangeClosed(2, 7).mapToObj(id -> product(id, "Product " + id, true)).toList());

        BusinessRuleException problem = assertThrows(BusinessRuleException.class, () -> service.connect(1L, 9L));

        assertEquals("TOO_MANY_MATCHES", problem.getCode());
    }

    @Test
    void customersSeeOnlyProductsThatAreForSale() {
        when(products.existsById(1L)).thenReturn(true);
        when(products.findById(1L)).thenReturn(Optional.of(product(1L, "Bread", true)));
        when(matches.findByProduct(1L)).thenReturn(List.of(new ProductMatch(1L, 2L), new ProductMatch(1L, 3L)));
        when(products.findAllById(List.of(2L, 3L)))
                .thenReturn(List.of(product(2L, "Eggs", true), product(3L, "Butter", false)));

        assertEquals(List.of("Eggs"), names(service.getPublishedMatches(1L)));
        assertEquals(List.of("Butter", "Eggs"), names(service.getMatches(1L)));
    }

    private List<String> names(List<Product> found) {
        return found.stream().map(Product::getName).toList();
    }

    private Product product(Long id, String name, boolean isPublished) {
        Product product = new Product("SKU-" + id, name, "Fresh", "Kadai", null, new BigDecimal("50"), Map.of());
        ReflectionTestUtils.setField(product, "id", id);
        if (isPublished) {
            product.publish();
        }
        return product;
    }
}
