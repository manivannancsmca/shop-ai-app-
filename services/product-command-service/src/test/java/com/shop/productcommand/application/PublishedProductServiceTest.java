package com.shop.productcommand.application;

import com.shop.productcommand.domain.Category;
import com.shop.productcommand.domain.Product;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Limit;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PublishedProductServiceTest {

    private final ProductRepository repository = mock(ProductRepository.class);
    private final PublishedProductService service = new PublishedProductService(repository);
    private final Product milk = new Product("GRO-1", "Milk", "Fresh milk", "Green Valley",
            new Category("Dairy & Eggs"), BigDecimal.TEN, Map.of());

    @Test
    void anEmptyTextIsNoFilter() {
        when(repository.findPublished(null, "Dairy & Eggs", Limit.of(100))).thenReturn(List.of(milk));

        assertEquals(List.of(milk), service.find("  ", "Dairy & Eggs"));
    }

    @Test
    void aDraftIsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.of(milk));

        assertThrows(NotFoundException.class, () -> service.get(1L));

        milk.publish();
        assertEquals(milk, service.get(1L));
    }
}
