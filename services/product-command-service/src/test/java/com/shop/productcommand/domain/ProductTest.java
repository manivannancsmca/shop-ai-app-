package com.shop.productcommand.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the business rules. No Spring and no database, so it is very fast. */
class ProductTest {

    @Test
    void newProductIsDraft() {
        assertEquals(ProductStatus.DRAFT, newProduct().getStatus());
    }

    @Test
    void priceMustBeAboveZero() {
        Product product = newProduct();

        assertThrows(BusinessRuleException.class, () -> product.changePrice(BigDecimal.ZERO));
        assertEquals(new BigDecimal("57990"), product.getPrice());
    }

    @Test
    void draftCanBePublishedOnlyOnce() {
        Product product = newProduct();
        product.publish();

        assertEquals(ProductStatus.PUBLISHED, product.getStatus());
        assertThrows(BusinessRuleException.class, product::publish);
    }

    @Test
    void draftCannotBeRetired() {
        assertThrows(BusinessRuleException.class, newProduct()::retire);
    }

    @Test
    void retiredProductCannotBeChanged() {
        Product product = newProduct();
        product.publish();
        product.retire();

        assertThrows(BusinessRuleException.class, () -> product.changePrice(new BigDecimal("100")));
        assertThrows(BusinessRuleException.class, () -> product.changePhoto("photo-1"));
    }

    private Product newProduct() {
        return new Product("LAP-1042", "Arulon Book 14", "A quiet laptop", "Arulon",
                new Category("Laptops"), new BigDecimal("57990"), Map.of("Weight", "1.3 kg"));
    }
}
