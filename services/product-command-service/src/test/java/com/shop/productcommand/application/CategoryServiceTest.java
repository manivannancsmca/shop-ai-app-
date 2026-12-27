package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryServiceTest {

    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final CategoryService service = new CategoryService(categories, products);
    private final Category garden = new Category("Garden");

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(garden, "id", 5L); // normally the database sets the id
        when(categories.findById(5L)).thenReturn(Optional.of(garden));
        when(categories.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void removesSpacesThatNobodyNeeds() {
        assertEquals("Garden Tools", service.create("  Garden   Tools ").getName());
    }

    @Test
    void aNameCannotBeThereTwice() {
        when(categories.findByNameIgnoreCase("garden")).thenReturn(Optional.of(garden));

        BusinessRuleException error = assertThrows(BusinessRuleException.class, () -> service.create("garden"));

        assertEquals("CATEGORY_ALREADY_EXISTS", error.getCode());
        verify(categories, never()).save(any());
    }

    @Test
    void renamesACategoryWithoutProducts() {
        assertEquals("Garden Tools", service.rename(5L, "Garden Tools").getName());
    }

    @Test
    void canChangeOnlyABigLetter() {
        when(categories.findByNameIgnoreCase("GARDEN")).thenReturn(Optional.of(garden));

        assertEquals("GARDEN", service.rename(5L, "GARDEN").getName());
    }

    @Test
    void theNameOfACategoryWithProductsStays() {
        when(products.existsByCategoryId(5L)).thenReturn(true);

        BusinessRuleException error =
                assertThrows(BusinessRuleException.class, () -> service.rename(5L, "Garden Tools"));

        assertEquals("CATEGORY_HAS_PRODUCTS", error.getCode());
        assertEquals("Garden", garden.getName());
    }

    @Test
    void anUnknownCategoryIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.rename(99L, "Garden Tools"));
    }
}
